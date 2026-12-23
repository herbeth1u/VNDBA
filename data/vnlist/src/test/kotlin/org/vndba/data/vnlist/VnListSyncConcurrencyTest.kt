package org.vndba.data.vnlist

import androidx.room3.useReaderConnection
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkException
import org.vndba.data.vnlist.model.VnListSyncFailure
import org.vndba.data.vnlist.model.VnListSyncState
import org.vndba.data.vnlist.model.VnListSyncTrigger
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlin.coroutines.CoroutineContext

/**
 * One run at a time (`L5-I9` to `L5-I12`). The dispatcher is a `StandardTestDispatcher`: `runCurrent()` brings a second
 * call up to its wait before the test goes on, which an unconfined dispatcher does not promise.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VnListSyncConcurrencyTest {
    /** Stops the request number [index] until [open] is called. */
    private class Gate(
        list: FakeVndbList,
        index: Int,
    ) {
        private val reached = CompletableDeferred<Unit>()
        private val opened = CompletableDeferred<Unit>()

        init {
            list.beforeAnswer = {
                if (it == index) {
                    reached.complete(Unit)
                    opened.await()
                }
            }
        }

        suspend fun awaitRequest() = reached.await()

        fun open() = opened.complete(Unit)
    }

    /** Keeps the next block that is dispatched after [holdNext], until [release]. */
    private class HoldingDispatcher(
        private val delegate: CoroutineDispatcher,
    ) : CoroutineDispatcher() {
        @Volatile
        var holdNext = false
        val held = CompletableDeferred<Pair<CoroutineContext, Runnable>>()

        override fun dispatch(
            context: CoroutineContext,
            block: Runnable,
        ) {
            if (holdNext) {
                holdNext = false
                held.complete(context to block)
            } else {
                delegate.dispatch(context, block)
            }
        }

        suspend fun release() = held.await().let { (context, block) -> delegate.dispatch(context, block) }
    }

    private fun concurrencyTest(
        entries: List<FakeListEntry>,
        block: suspend TestScope.(SyncHarness) -> Unit,
    ) = runTest { SyncHarness(entries, StandardTestDispatcher(testScheduler)).use { block(it) } }

    private suspend fun SyncHarness.rowCount(table: String): Long =
        database.useReaderConnection { connection ->
            connection.usePrepared("SELECT COUNT(*) FROM $table") {
                it.step()
                it.getLong(0)
            }
        }

    @Test
    fun twoCallsShareOneRun() =
        concurrencyTest(fakeEntries(5)) { harness ->
            harness.sync()

            // The second call joins the run, and asks for the full read that was not due when it is manual.
            val cases = mapOf(VnListSyncTrigger.Automatic to emptyList(), VnListSyncTrigger.Manual to listOf("ids after nothing"))
            for ((trigger, more) in cases) {
                harness.advance(300)
                val requests =
                    harness.requestsOf {
                        val gate = Gate(harness.list, harness.list.asked.size)
                        val first = async { harness.sync() }
                        gate.awaitRequest()
                        val second = async { harness.sync(trigger) }
                        runCurrent()
                        assertFalse("it waits for the end of the run", second.isCompleted)
                        gate.open()
                        first.await()
                        second.await()
                    }
                assertEquals("$trigger", listOf("labels", "recent 1") + more, requests)
            }

            harness.advance(300)
            val failing = harness.list.asked.size
            val reached = CompletableDeferred<Unit>()
            val opened = CompletableDeferred<Unit>()
            harness.list.beforeAnswer = {
                if (it == failing) {
                    reached.complete(Unit)
                    opened.await()
                    throw IOException("offline")
                }
            }
            val first = async { runCatching { harness.sync() } }
            reached.await()
            val second = async { runCatching { harness.sync() } }
            runCurrent()
            opened.complete(Unit)

            val failure = first.await().exceptionOrNull()
            assertTrue("the call that started the run throws, got $failure", failure is NetworkException.Offline)
            assertTrue("the call that joined it returns", second.await().isSuccess)
        }

    @Test
    fun aPullThatArrivesAfterTheDecisionGetsItsOwnRun() =
        runTest {
            val dispatcher = HoldingDispatcher(StandardTestDispatcher(testScheduler))
            var reads = 0
            var holdAt = Int.MAX_VALUE
            val clockOf = { clock: Clock ->
                object : Clock() {
                    override fun getZone(): ZoneId = clock.zone

                    override fun withZone(zone: ZoneId): Clock = this

                    override fun instant(): Instant {
                        if (++reads == holdAt) dispatcher.holdNext = true
                        return clock.instant()
                    }
                }
            }
            SyncHarness(fakeEntries(5), dispatcher, clockOf).use { harness ->
                harness.sync()
                harness.advance(300)
                // An automatic run without a full read reads the clock for the freshness, the plan and the last write.
                holdAt = reads + 3
                val before = harness.list.asked.size

                val automatic = async { harness.sync() }
                dispatcher.held.await()
                val pull = async { harness.sync(VnListSyncTrigger.Manual) }
                runCurrent()

                assertEquals("the run decided to skip the full read", listOf("labels", "recent 1"), harness.list.asked.drop(before))
                assertFalse(automatic.isCompleted)
                assertFalse(pull.isCompleted)

                dispatcher.release()
                automatic.await()
                pull.await()

                assertEquals(
                    "a second run, after the first",
                    listOf("labels", "recent 1", "labels", "recent 1", "ids after nothing"),
                    harness.list.asked.drop(before),
                )
            }
        }

    @Test
    fun anotherOwnerCancelsTheRunAndClearsTheList() =
        concurrencyTest(fakeEntries(250)) { harness ->
            val gate = Gate(harness.list, index = 3)
            val first = async { harness.sync(ownerId = "u1") }
            gate.awaitRequest()
            assertEquals(200, harness.localIds().size)

            harness.list.entries = (1_000..1_004).map(::fakeEntry)
            harness.sync(ownerId = "u2") {
                // Before the first request of `u2`: the full read would remove the rows of `u1` too, but only at its end.
                assertEquals("no entry of u1 stays", emptyList<Int>(), harness.localIds())
                true
            }

            first.await()
            assertEquals((1_000..1_004).toList(), harness.localIds())
            assertEquals("u2", harness.local.syncRecord()?.ownerId)
            assertEquals(VnListSyncState(isSyncing = false, lastSyncedAt = SYNC_START, failure = null), harness.state())
        }

    @Test
    fun clearListStopsTheRun() =
        concurrencyTest(fakeEntries(250)) { harness ->
            val gate = Gate(harness.list, index = 3)
            val run = async { harness.sync() }
            gate.awaitRequest()
            assertTrue(harness.state().isSyncing)

            harness.repository.clearList()
            // The answer that the run waited for would come now: nothing is left to write it.
            gate.open()
            run.await()
            runCurrent()

            for (table in listOf("vn", "ulist", "label", "ulist_label", "list_sync")) {
                assertEquals("$table must be empty", 0L, harness.rowCount(table))
            }
            assertEquals(VnListSyncState(isSyncing = false, lastSyncedAt = null, failure = null), harness.state())
        }

    @Test
    fun aCancelledRunIsNotAFailure() =
        concurrencyTest(fakeEntries(250)) { harness ->
            harness.loseConnectionAt(0)
            assertTrue(runCatching { harness.sync() }.isFailure)
            assertEquals(VnListSyncFailure.Offline, harness.state().failure)

            val gate = Gate(harness.list, harness.list.asked.size + 3)
            val caller = launch { harness.sync() }
            gate.awaitRequest()
            val joined = async { harness.sync() }
            runCurrent()

            caller.cancelAndJoin()
            joined.await()

            assertEquals(VnListSyncState(isSyncing = false, lastSyncedAt = null, failure = VnListSyncFailure.Offline), harness.state())
            assertEquals("the saved pages stay", 200, harness.localIds().size)

            harness.sync()
            assertEquals((1..250).toList(), harness.localIds())
            assertEquals(VnListSyncState(isSyncing = false, lastSyncedAt = SYNC_START, failure = null), harness.state())
        }
}
