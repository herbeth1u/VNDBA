package org.vndba.data.vnlist

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.testing.CountingDispatcher
import org.vndba.data.vnlist.model.VnListEntry
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.VnId
import kotlin.time.Duration.Companion.seconds

/** The algorithm is tested by `VnListSyncTest` and `VnListSyncConcurrencyTest`. */
@OptIn(ExperimentalCoroutinesApi::class)
class VnListRepositoryTest {
    @Test
    fun everyFunctionRunsOnTheIoDispatcher() =
        runTest {
            val counting = CountingDispatcher()
            SyncHarness(fakeEntries(1), counting).use { harness ->
                val repository = harness.repository

                suspend fun assertDispatched(
                    name: String,
                    block: suspend () -> Unit,
                ) {
                    val before = counting.count
                    block()
                    assertTrue("$name did not use the io dispatcher", counting.count > before)
                }

                assertDispatched("sync") { harness.sync() }
                assertDispatched("syncState") { repository.syncState.first() }
                assertDispatched("observeEntryCount") { repository.observeEntryCount().first() }
                assertDispatched("observeCards") { repository.observeCards().first() }
                assertDispatched("observeEntry") { repository.observeEntry(VnId(1)).first() }
                assertDispatched("observeEntries") { repository.observeEntries(setOf(VnId(1))).first() }
                assertDispatched("observeLabels") { repository.observeLabels().first() }
                assertDispatched("clearList") { repository.clearList() }
            }
        }

    // Room runs its queries on its own context: the collections are on a real dispatcher, with a timeout.
    @Test
    fun observeEntryEmitsOnlyRealChanges() =
        runTest {
            SyncHarness(emptyList(), UnconfinedTestDispatcher(testScheduler)).use { harness ->
                harness.local.saveEntries(listOf(syntheticEntry(7)))
                val entries = Channel<VnListEntry?>(Channel.UNLIMITED)
                val queries = Channel<VnListEntryRow?>(Channel.UNLIMITED)
                val collectors =
                    listOf(
                        backgroundScope.launch(Dispatchers.Default) { harness.repository.observeEntry(VnId(7)).collect(entries::send) },
                        backgroundScope.launch(Dispatchers.Default) {
                            harness.database
                                .vnListDao()
                                .observeEntry(7)
                                .collect(queries::send)
                        },
                    )
                assertEquals(VnListEntry(vote = null, notes = "note 7", labels = listOf(LabelId.BuiltIn.Dropped, LabelId.Custom(12))), entries.next())
                queries.next()

                harness.local.saveEntries(listOf(syntheticEntry(3)))
                // The query has run again for the write to the other entry.
                queries.next()
                harness.local.saveEntries(listOf(syntheticEntry(7).copy(vote = 90)))

                assertEquals(VnListEntry(vote = 90, notes = "note 7", labels = listOf(LabelId.BuiltIn.Dropped, LabelId.Custom(12))), entries.next())
                // The harness closes the database: a query that still runs would fail.
                collectors.forEach { it.cancelAndJoin() }
            }
        }

    @Test
    fun observeEntriesEmitsOnlyRealChanges() =
        runTest {
            SyncHarness(emptyList(), UnconfinedTestDispatcher(testScheduler)).use { harness ->
                harness.local.saveEntries(listOf(syntheticEntry(7)))
                assertEquals(listOf(emptyMap<VnId, VnListEntry>()), harness.repository.observeEntries(emptySet()).toList())

                val entries = Channel<Map<VnId, VnListEntry>>(Channel.UNLIMITED)
                val queries = Channel<List<VnListLinkedEntryRow>>(Channel.UNLIMITED)
                val collectors =
                    listOf(
                        backgroundScope.launch(Dispatchers.Default) {
                            harness.repository.observeEntries(setOf(VnId(7), VnId(8))).collect(entries::send)
                        },
                        backgroundScope.launch(Dispatchers.Default) {
                            harness.database
                                .vnListDao()
                                .observeEntries(listOf(7, 8))
                                .collect(queries::send)
                        },
                    )
                val first = VnListEntry(vote = null, notes = "note 7", labels = listOf(LabelId.BuiltIn.Dropped, LabelId.Custom(12)))
                assertEquals(mapOf(VnId(7) to first), entries.next())
                queries.next()

                harness.local.saveEntries(listOf(syntheticEntry(3)))
                // The query has run again for the write to the other entry.
                queries.next()
                harness.local.saveEntries(listOf(syntheticEntry(7).copy(vote = 90)))

                assertEquals(mapOf(VnId(7) to first.copy(vote = 90)), entries.next())
                // The harness closes the database: a query that still runs would fail.
                collectors.forEach { it.cancelAndJoin() }
            }
        }

    private suspend fun <T> Channel<T>.next(): T = withContext(Dispatchers.Default) { withTimeout(10.seconds) { receive() } }
}
