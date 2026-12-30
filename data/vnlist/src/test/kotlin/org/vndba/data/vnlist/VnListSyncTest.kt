package org.vndba.data.vnlist

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.logging.ExpectedFailure
import org.vndba.core.network.NetworkException
import org.vndba.data.vnlist.model.VnListSyncFailure
import org.vndba.data.vnlist.model.VnListSyncState
import org.vndba.data.vnlist.model.VnListSyncTrigger
import org.vndba.support.vndbmodel.VnId
import java.io.IOException

private const val FIRST_PAGE = "ids after nothing"

/** The algorithm of the synchronisation against a fake VNDB and a real database in memory. */
@OptIn(ExperimentalCoroutinesApi::class)
class VnListSyncTest {
    /** Runs [block] on a new harness, so that one test can go through several cases. */
    private suspend fun TestScope.withList(
        entries: List<FakeListEntry>,
        block: suspend SyncHarness.() -> Unit,
    ) = SyncHarness(entries, UnconfinedTestDispatcher(testScheduler)).use { it.block() }

    private fun syncTest(block: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) { block() }

    private suspend fun SyncHarness.failureOfSync(trigger: VnListSyncTrigger = VnListSyncTrigger.Automatic): Throwable? = runCatching { sync(trigger) }.exceptionOrNull()

    private fun SyncHarness.remoteIds(): List<Int> = list.entries.map { it.id }.sorted()

    private suspend fun SyncHarness.labelIdsOf(id: Int): List<Int> =
        repository
            .observeCards()
            .first()
            .single { it.id == VnId(id) }
            .labels
            .map { it.id }

    @Test
    fun aFirstSyncMirrorsTheWholeList() =
        syncTest {
            val pages =
                mapOf(
                    0 to listOf(FIRST_PAGE),
                    1 to listOf(FIRST_PAGE),
                    100 to listOf(FIRST_PAGE),
                    101 to listOf(FIRST_PAGE, "ids after 100"),
                    250 to listOf(FIRST_PAGE, "ids after 100", "ids after 200"),
                )
            for ((count, byId) in pages) {
                withList(fakeEntries(count)) {
                    // The fake refuses anything but `GET /ulist_labels` and `POST /ulist` (`L5-I15`).
                    val requests = requestsOf { sync() }

                    assertEquals("$count entries", listOf("labels", "recent 1") + byId, requests)
                    assertEquals("$count entries", remoteIds(), localIds())
                    assertEquals(count, repository.observeEntryCount().first())
                    assertEquals(VnListSyncState(isSyncing = false, lastSyncedAt = SYNC_START, failure = null), state())
                }
            }
        }

    @Test
    fun aFirstSyncThatFailsLeavesAnIncompleteList() =
        syncTest {
            withList(fakeEntries(250)) {
                loseConnectionAt(3)

                assertTrue(failureOfSync() is NetworkException.Offline)

                assertEquals("the 100 newest and the 100 first", (1..100).toList() + (151..250), localIds())
                assertEquals(VnListSyncState(isSyncing = false, lastSyncedAt = null, failure = VnListSyncFailure.Offline), state())

                sync()
                advance(300)
                loseConnectionAt(0)
                assertTrue(failureOfSync() is NetworkException.Offline)
                assertEquals(VnListSyncState(isSyncing = false, lastSyncedAt = SYNC_START, failure = VnListSyncFailure.Offline), state())
            }
        }

    @Test
    fun anInterruptedFirstSyncResumesAfterTheLastSavedPage() =
        syncTest {
            for (trigger in VnListSyncTrigger.entries) {
                for (days in listOf(0L, 30L)) {
                    withList(fakeEntries(250)) {
                        loseConnectionAt(3)
                        failureOfSync()
                        advance(days * 86_400)

                        val requests = requestsOf { sync(trigger) }

                        assertEquals(
                            "$trigger after $days days",
                            listOf("ids after 100", "ids after 200"),
                            requests.filter { it.startsWith("ids") },
                        )
                        assertEquals(remoteIds(), localIds())
                        assertEquals(clock.instant, state().lastSyncedAt)
                    }
                }
            }
        }

    @Test
    fun anAutomaticSyncOfAFreshListSendsNoRequest() =
        syncTest {
            withList(fakeEntries(5)) {
                sync()
                advance(299)
                val states = mutableListOf<VnListSyncState>()
                val collection = backgroundScope.launch { repository.syncState.toList(states) }

                val none = requestsOf { sync { error("The permission must not be read") } }

                assertEquals(emptyList<String>(), none)
                assertFalse(states.any { it.isSyncing })
                collection.cancel()

                advance(1)
                assertEquals("due at 300 s, without a read by id", listOf("labels", "recent 1"), requestsOf { sync() })

                advance(1)
                assertEquals(
                    "a manual run always reads the whole list",
                    listOf("labels", "recent 1", FIRST_PAGE),
                    requestsOf { sync(VnListSyncTrigger.Manual) },
                )
            }
        }

    @Test
    fun theIncrementalReadStopsAtAStrictlyLowerLastmod() =
        syncTest {
            for ((added, pages) in mapOf(0 to 1, 1 to 1, 98 to 1, 99 to 2, 100 to 2, 101 to 2, 250 to 3)) {
                withList(fakeEntries(300)) {
                    sync()
                    list.entries = fakeEntries(300 + added)
                    advance(300)

                    val requests = requestsOf { sync() }

                    assertEquals("$added new entries", listOf("labels") + (1..pages).map { "recent $it" }, requests)
                    assertEquals("$added new entries", remoteIds(), localIds())
                }
            }

            // Three entries share the watermark: all three are saved again, and an older one is not.
            withList(fakeEntries(6) + (7..9).map { FakeListEntry(it, lastmod = 1_700_000_100) }) {
                sync()
                list.entries = list.entries.map { it.copy(labels = listOf(1)) }
                advance(300)

                sync()

                assertEquals(listOf(emptyList(), listOf(1), listOf(1), listOf(1)), (6..9).map { labelIdsOf(it) })
            }
        }

    @Test
    fun anInterruptedIncrementalReadSavesNothing() =
        syncTest {
            withList(fakeEntries(300)) {
                sync()
                val before = local.syncRecord()
                list.entries = fakeEntries(450)
                advance(300)
                loseConnectionAt(2)

                assertTrue(failureOfSync() is NetworkException.Offline)

                assertEquals((1..300).toList(), localIds())
                assertEquals(before, local.syncRecord())

                sync()
                assertEquals(remoteIds(), localIds())
            }
        }

    @Test
    fun aManualSyncRemovesWhatVndbNoLongerReturns() =
        syncTest {
            withList(fakeEntries(250)) {
                sync()
                val removals = listOf(setOf(1, 125, 250), (101..200).toSet(), (1..250).toSet())
                for (removed in removals) {
                    list.entries = list.entries.filterNot { it.id in removed }

                    sync(VnListSyncTrigger.Manual)

                    assertEquals(remoteIds(), localIds())
                }
            }

            for ((age, removes) in mapOf(86_399L to false, 86_400L to true)) {
                withList(fakeEntries(10).map { it.copy(labels = listOf(1)) }) {
                    sync()
                    // The entry 5 is removed, and the entry 6 loses its label without a new `lastmod` (`API-PIT-38`).
                    list.entries = list.entries.filterNot { it.id == 5 }.map { if (it.id == 6) it.copy(labels = emptyList()) else it }
                    advance(age)

                    sync()

                    assertEquals("$age s after the last full read", removes, 5 !in localIds())
                    assertEquals("$age s after the last full read", removes, labelIdsOf(6).isEmpty())
                }
            }
        }

    @Test
    fun aListThatChangesDuringTheReadLosesNothing() =
        syncTest {
            withList(fakeEntries(250).filterNot { it.id == 10 }) {
                sync()
                val unchanged = remoteIds() - setOf(50, 220)
                advance(1)
                val secondPage = list.asked.size + 3
                list.beforeAnswer = { index ->
                    if (index == secondPage) {
                        list.entries = list.entries.filterNot { it.id in setOf(50, 220) } + FakeListEntry(10, lastmod = 1_750_000_000)
                    }
                }

                sync(VnListSyncTrigger.Manual)
                assertTrue(localIds().containsAll(unchanged))
                assertFalse("not yet read when it was removed", 220 in localIds())

                advance(300)
                sync()
                assertTrue("the next incremental read brings the addition", 10 in localIds())

                sync(VnListSyncTrigger.Manual)
                assertEquals(remoteIds(), localIds())
            }
        }

    @Test
    fun aFullReadThatWasInterruptedIsResumedOrRestarted() =
        syncTest {
            val cases =
                listOf(
                    Triple(VnListSyncTrigger.Automatic, 86_399L, "ids after 100"),
                    Triple(VnListSyncTrigger.Automatic, 86_400L, FIRST_PAGE),
                    Triple(VnListSyncTrigger.Manual, 1L, FIRST_PAGE),
                )
            for ((trigger, age, firstRead) in cases) {
                withList(fakeEntries(250)) {
                    sync()
                    advance(10)
                    loseConnectionAt(3)
                    assertTrue(failureOfSync(VnListSyncTrigger.Manual) is NetworkException.Offline)
                    advance(age)

                    val requests = requestsOf { sync(trigger) }

                    assertEquals("$trigger after $age s", firstRead, requests.first { it.startsWith("ids") })
                    assertEquals(remoteIds(), localIds())
                    assertNull(local.syncRecord()?.fullReadStartedAt)
                }
            }
        }

    @Test
    fun theMirrorFollowsThePermission() =
        syncTest {
            val entries = fakeEntries(20).map { it.copy(isPrivate = it.id % 4 == 0) }
            withList(entries) {
                sync()
                assertEquals(20, localIds().size)

                advance(300)
                list.canReadPrivate = false
                val lost = requestsOf { sync(storedReadPrivate = true) }
                assertEquals(FIRST_PAGE, lost.last())
                assertEquals(entries.filterNot { it.isPrivate }.map { it.id }, localIds())

                advance(300)
                list.canReadPrivate = true
                val back = requestsOf { sync(storedReadPrivate = false) }
                assertEquals(FIRST_PAGE, back.last())
                assertEquals(20, localIds().size)

                // The stored permission already changed: the list is due, whatever its age.
                list.canReadPrivate = false
                sync(storedReadPrivate = false)
                assertEquals(15, localIds().size)
            }

            // The permission is lost while a full read is in progress: it starts again.
            withList(fakeEntries(250).map { it.copy(isPrivate = it.id % 50 == 0) }) {
                loseConnectionAt(3)
                failureOfSync()
                list.canReadPrivate = false

                val requests = requestsOf { sync(storedReadPrivate = true) }

                assertEquals(FIRST_PAGE, requests.first { it.startsWith("ids") })
                assertEquals(245, localIds().size)
            }
        }

    private class OtherExpectedFailure :
        Exception("expected"),
        ExpectedFailure

    @Test
    fun everyFailureMapsToOneState() =
        syncTest {
            val failures =
                listOf(
                    NetworkException.Offline("GET /authinfo", IOException()) to VnListSyncFailure.Offline,
                    NetworkException.RateLimited("GET /authinfo", null) to VnListSyncFailure.RateLimited,
                    NetworkException.Server("GET /authinfo", 503) to VnListSyncFailure.Server,
                    NetworkException.Unauthorized("GET /authinfo") to null,
                    OtherExpectedFailure() to null,
                    NetworkException.Malformed("GET /authinfo", "reason") to VnListSyncFailure.Unexpected,
                    NetworkException.Unknown("GET /authinfo", 400, null) to VnListSyncFailure.Unexpected,
                    IllegalStateException("boom") to VnListSyncFailure.Unexpected,
                )
            withList(fakeEntries(3)) {
                for ((failure, expected) in failures) {
                    val thrown = runCatching { sync(VnListSyncTrigger.Manual) { throw failure } }.exceptionOrNull()

                    // By class: the test runtime can copy an exception that crosses `coroutineScope`.
                    assertEquals(failure::class, thrown?.let { it::class })
                    assertEquals("$failure", expected, state().failure)
                    assertFalse(state().isSyncing)
                }

                loseConnectionAt(0)
                failureOfSync()
                assertEquals(VnListSyncFailure.Offline, state().failure)

                sync()
                assertNull("a success clears it", state().failure)
            }
        }

    @Test
    fun anInvalidPageRemovesNothing() =
        syncTest {
            val invalidPages =
                mapOf(
                    "empty, with more" to pageJson(emptyList(), more = true),
                    "a repeated id" to pageJson(listOf(fakeEntry(101), fakeEntry(101)), more = false),
                    "starts at the cursor" to pageJson(listOf(fakeEntry(100), fakeEntry(102)), more = false),
                    "starts before the cursor" to pageJson(listOf(fakeEntry(99), fakeEntry(102)), more = false),
                )
            for ((name, body) in invalidPages) {
                withList(fakeEntries(250)) {
                    sync()
                    advance(10)
                    val secondPage = list.asked.size + 3
                    list.replaceAnswer = { index -> body.takeIf { index == secondPage } }

                    val failure = failureOfSync(VnListSyncTrigger.Manual)

                    assertTrue("$name: $failure", failure is IllegalStateException)
                    assertEquals(name, VnListSyncFailure.Unexpected, state().failure)
                    assertEquals(name, (1..250).toList(), localIds())
                    val record = local.syncRecord()
                    assertEquals(name, VnId(100), record?.fullReadCursor)
                    assertEquals(name, clock.instant.epochSecond, record?.fullReadStartedAt)
                    assertEquals(name, SYNC_START, state().lastSyncedAt)
                }
            }
        }
}
