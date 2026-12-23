package org.vndba.data.vnlist

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.testing.CountingDispatcher

/** The algorithm is tested by `VnListSyncTest` and `VnListSyncConcurrencyTest`. */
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
                assertDispatched("observeLabels") { repository.observeLabels().first() }
                assertDispatched("clearList") { repository.clearList() }
            }
        }
}
