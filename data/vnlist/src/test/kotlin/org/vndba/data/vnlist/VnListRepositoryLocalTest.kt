package org.vndba.data.vnlist

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.data.vnlist.model.UlistEntryLabel
import org.vndba.data.vnlist.model.UlistLabel
import org.vndba.data.vnlist.model.VnLabel
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage
import java.time.Instant

/** The local functions of the Repository, over the in-memory database of the module (`L3-I10` to `L3-I12`). */
class VnListRepositoryLocalTest {
    private val database = inMemoryListDatabase()
    private val counting = CountingDispatcher()

    private fun repository(dispatcher: CoroutineDispatcher = Dispatchers.Unconfined) = VnListRepository(silentRemote(), VnListDatabaseDataSource(database.vnListDao()), TestAppDispatchers(dispatcher))

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun anEntryRoundTrips() =
        runTest {
            val repository = repository()
            val entry = syntheticEntry(5)

            repository.saveEntries(listOf(entry))
            val card = repository.observeCards().first().single()

            assertEquals(VnId(5), card.id)
            assertEquals(entry.vn.title, card.title)
            assertEquals(entry.vn.alttitle, card.alttitle)
            assertEquals("ja", card.olang)
            assertEquals(entry.vn.released, card.released)
            assertEquals(entry.vn.length, card.length)
            assertEquals(entry.vn.lengthMinutes, card.lengthMinutes)
            assertEquals(entry.vn.lengthVotes, card.lengthVotes)
            assertEquals(entry.vn.rating, card.rating)
            assertEquals(entry.vn.votecount, card.votecount)
            assertEquals(entry.vote, card.vote)
            assertEquals(entry.voted, card.voted)
            assertEquals(entry.added, card.added)
            assertEquals(entry.lastmod, card.lastmod)
            assertEquals(entry.notes, card.notes)
            assertEquals(listOf(2, 10), card.labelIds)
            assertEquals(VnImage(null, null, "https://example.invalid/t/5.jpg", ImageSize(256, 384), null, 0.0, 0.1, null), card.image)
        }

    @Test
    fun savingAnEntryAgainReplacesItsLinks() =
        runTest {
            val repository = repository()
            val entry = syntheticEntry(5)
            repository.saveEntries(listOf(entry))

            repository.saveEntries(listOf(entry.copy(labels = listOf(UlistEntryLabel(3, null)))))

            assertEquals(
                listOf(3),
                repository
                    .observeCards()
                    .first()
                    .single()
                    .labelIds,
            )
        }

    @Test
    fun aLabelIdThatIsNotInTheTableIsStoredAndNotListed() =
        runTest {
            val repository = repository()
            repository.saveLabels(listOf(UlistLabel(1, isPrivate = false, label = "Playing", count = null)))

            repository.saveEntries(listOf(syntheticEntry(5).copy(labels = listOf(UlistEntryLabel(1, null), UlistEntryLabel(99, null)))))

            assertEquals(
                listOf(1, 99),
                repository
                    .observeCards()
                    .first()
                    .single()
                    .labelIds,
            )
            assertEquals(listOf(1), repository.observeLabels().first().map { it.id })
        }

    @Test
    fun theLaterEntryOfARepeatedIdWins() =
        runTest {
            val repository = repository()
            val first = syntheticEntry(5)
            val later = first.copy(vn = first.vn.copy(title = "Later"), labels = listOf(UlistEntryLabel(4, null)))

            repository.saveEntries(listOf(first, later))

            val card = repository.observeCards().first().single()
            assertEquals("Later", card.title)
            assertEquals(listOf(4), card.labelIds)
        }

    @Test
    fun labelCountsAreComputedLocally() =
        runTest {
            val repository = repository()
            repository.saveLabels(listOf(UlistLabel(10, isPrivate = false, label = "A", count = 99)))

            // The entries 5 and 10 carry the label 10 (10 + i % 5).
            repository.saveEntries(listOf(syntheticEntry(5), syntheticEntry(10), syntheticEntry(11)))

            assertEquals(listOf(VnLabel(10, isPrivate = false, label = "A", count = 2)), repository.observeLabels().first())
        }

    @Test
    fun saveLabelsReplacesTheSet() =
        runTest {
            val repository = repository()

            fun label(id: Int) = UlistLabel(id, isPrivate = id >= 10, label = "L$id", count = null)

            repository.saveLabels(listOf(label(1), label(2)))
            repository.saveLabels(listOf(label(2), label(10)))

            assertEquals(listOf(2, 10), repository.observeLabels().first().map { it.id })
            assertEquals(listOf(false, true), repository.observeLabels().first().map { it.isPrivate })

            repository.saveLabels(emptyList())
            assertEquals(emptyList<VnLabel>(), repository.observeLabels().first())
        }

    @Test
    fun clearListEmptiesFourTables() =
        runTest {
            val repository = repository()
            repository.saveLabels(listOf(UlistLabel(1, isPrivate = false, label = "Playing", count = null)))
            repository.saveEntries(listOf(syntheticEntry(1), syntheticEntry(2)))
            assertEquals(2, repository.entryCount())

            repository.clearList()

            assertEquals(0, repository.entryCount())
            assertEquals(emptyList<VnId>(), repository.observeCards().first().map { it.id })
            assertEquals(emptyList<VnLabel>(), repository.observeLabels().first())
            assertNull(repository.highestLastmod())
            assertEquals(emptySet<VnId>(), repository.entryIds())
        }

    @Test
    fun emptyCallsAreValid() =
        runTest {
            val repository = repository()

            repository.saveEntries(emptyList())
            repository.deleteEntries(emptySet())
            repository.saveLabels(emptyList())

            assertEquals(0, repository.entryCount())
            assertEquals(emptyList<VnLabel>(), repository.observeLabels().first())
        }

    @Test
    fun deleteIdsAndLastmodFollowTheRows() =
        runTest {
            val repository = repository()
            repository.saveEntries(syntheticEntries(5))

            repository.deleteEntries(setOf(VnId(2), VnId(4), VnId(999)))

            assertEquals(setOf(VnId(1), VnId(3), VnId(5)), repository.entryIds())
            assertEquals(Instant.ofEpochSecond(1_650_000_005L), repository.highestLastmod())
        }

    @Test
    fun everyFunctionRunsOnTheIoDispatcher() =
        runTest {
            val repository = repository(counting)

            suspend fun assertDispatched(
                name: String,
                block: suspend () -> Unit,
            ) {
                val before = counting.count
                block()
                assertTrue("$name did not use the io dispatcher", counting.count > before)
            }

            assertDispatched("saveLabels") { repository.saveLabels(listOf(UlistLabel(1, false, "A", null))) }
            assertDispatched("saveEntries") { repository.saveEntries(listOf(syntheticEntry(1))) }
            assertDispatched("observeCards") { repository.observeCards().first() }
            assertDispatched("observeLabels") { repository.observeLabels().first() }
            assertDispatched("entryIds") { repository.entryIds() }
            assertDispatched("highestLastmod") { repository.highestLastmod() }
            assertDispatched("entryCount") { repository.entryCount() }
            assertDispatched("deleteEntries") { repository.deleteEntries(setOf(VnId(1))) }
            assertDispatched("clearList") { repository.clearList() }
        }
}
