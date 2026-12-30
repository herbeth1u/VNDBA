package org.vndba.data.vnlist

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.data.vnlist.model.ListSyncRecord
import org.vndba.data.vnlist.model.UlistEntryLabel
import org.vndba.data.vnlist.model.UlistLabel
import org.vndba.data.vnlist.model.VnLabel
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage

/** The database source, over the in-memory database of the module (`L3-I10` to `L3-I12`, ARCH-DATA-16). */
class VnListDatabaseDataSourceTest : KoinTest {
    private val database = inMemoryListDatabase()

    @get:Rule
    val koinRule = KoinTestRule.create { modules(vnListDataModule, module { single { database.vnListDao() } }) }

    private val local: VnListDatabaseDataSource by inject()

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun singleCard() = local.observeCards().first().single()

    @Test
    fun anEntryRoundTrips() =
        runTest {
            val entry = syntheticEntry(5)

            local.saveEntries(listOf(entry))
            val card = singleCard()

            assertEquals(VnId(5), card.id)
            assertEquals(entry.vn.title, card.title)
            assertEquals(entry.vn.alttitle, card.alttitle)
            assertEquals(Language.Known.Japanese, card.olang)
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
            assertEquals(listOf(2, 10), card.labels.map { it.id })
            assertEquals(VnImage(null, null, "https://example.invalid/t/5.jpg", ImageSize(256, 384), null, 0.0, 0.1, null), card.image)
        }

    @Test
    fun savingAnEntryAgainReplacesItsLinks() =
        runTest {
            val entry = syntheticEntry(5)
            local.saveEntries(listOf(entry))

            local.saveEntries(listOf(entry.copy(labels = listOf(UlistEntryLabel(3, null)))))

            assertEquals(listOf(3), singleCard().labels.map { it.id })
        }

    @Test
    fun aLabelIdThatIsNotInTheTableIsStoredAndNotListed() =
        runTest {
            local.saveLabels(listOf(UlistLabel(1, isPrivate = false, label = "Playing", count = null)))

            local.saveEntries(listOf(syntheticEntry(5).copy(labels = listOf(UlistEntryLabel(1, null), UlistEntryLabel(99, null)))))

            assertEquals(listOf(1, 99), singleCard().labels.map { it.id })
            assertEquals(listOf(1), local.observeLabels().first().map { it.id.id })
        }

    @Test
    fun theLaterEntryOfARepeatedIdWins() =
        runTest {
            val first = syntheticEntry(5)
            val later = first.copy(vn = first.vn.copy(title = "Later"), labels = listOf(UlistEntryLabel(4, null)))

            local.saveEntries(listOf(first, later))
            assertEquals("Later", singleCard().title)
            assertEquals(listOf(4), singleCard().labels.map { it.id })

            local.saveRecentEntries(listOf(later, first), ListSyncRecord("u1", listRead = true))
            assertEquals(first.vn.title, singleCard().title)
        }

    @Test
    fun labelCountsAreComputedLocally() =
        runTest {
            local.saveLabels(listOf(UlistLabel(10, isPrivate = false, label = "A", count = 99)))

            // The entries 5 and 10 carry the label 10 (10 + i % 5).
            local.saveEntries(listOf(syntheticEntry(5), syntheticEntry(10), syntheticEntry(11)))

            assertEquals(listOf(VnLabel(LabelId.Custom(10), isPrivate = false, label = "A", count = 2)), local.observeLabels().first())
        }

    @Test
    fun saveLabelsReplacesTheSet() =
        runTest {
            fun label(id: Int) = UlistLabel(id, isPrivate = id >= 10, label = "L$id", count = null)

            local.saveLabels(listOf(label(1), label(2)))
            local.saveLabels(listOf(label(2), label(10)))

            assertEquals(listOf(2, 10), local.observeLabels().first().map { it.id.id })
            assertEquals(listOf(false, true), local.observeLabels().first().map { it.isPrivate })

            local.saveLabels(emptyList())
            assertEquals(emptyList<VnLabel>(), local.observeLabels().first())
        }

    @Test
    fun clearEmptiesTheList() =
        runTest {
            local.saveLabels(listOf(UlistLabel(1, isPrivate = false, label = "Playing", count = null)))
            local.saveRecentEntries(listOf(syntheticEntry(1), syntheticEntry(2)), ListSyncRecord("u1", listRead = true))
            assertEquals(2, local.entryCount())

            local.clear()

            assertEquals(0, local.entryCount())
            assertEquals(emptyList<VnId>(), local.observeCards().first().map { it.id })
            assertEquals(emptyList<VnLabel>(), local.observeLabels().first())
            assertEquals(emptySet<VnId>(), local.entryIds())
            assertNull(local.syncRecord())
        }

    @Test
    fun emptyCallsAreValid() =
        runTest {
            val record = ListSyncRecord("u1", listRead = true)

            local.saveEntries(emptyList())
            local.deleteEntries(emptySet())
            local.saveLabels(emptyList())
            local.saveRecentEntries(emptyList(), record)
            local.saveFullReadPage(emptyList(), after = null, through = null, record = record)

            assertEquals(0, local.entryCount())
            assertEquals(emptyList<VnLabel>(), local.observeLabels().first())
        }

    @Test
    fun deleteEntriesIgnoresAnUnknownId() =
        runTest {
            local.saveEntries(syntheticEntries(5))

            local.deleteEntries(setOf(VnId(2), VnId(4), VnId(999)))

            assertEquals(setOf(VnId(1), VnId(3), VnId(5)), local.entryIds())
            assertEquals(3, local.observeEntryCount().first())
        }

    @Test
    fun aNullBoundOfAPageIsTheEndOfTheList() =
        runTest {
            val record = ListSyncRecord("u1", listRead = true)
            local.saveEntries(syntheticEntries(5))

            local.saveFullReadPage(listOf(syntheticEntry(2)), after = null, through = VnId(3), record = record)
            assertEquals(setOf(VnId(2), VnId(4), VnId(5)), local.entryIds())

            local.saveFullReadPage(listOf(syntheticEntry(4)), after = VnId(3), through = null, record = record)
            assertEquals(setOf(VnId(2), VnId(4)), local.entryIds())
        }

    @Test
    fun aRecordMakesARoundTrip() =
        runTest {
            assertNull(local.syncRecord())
            assertNull(local.observeSyncRecord().first())

            val everyMemberNull = ListSyncRecord(ownerId = "u1", listRead = false)
            val everyMemberSet =
                ListSyncRecord(
                    ownerId = "u2",
                    listRead = true,
                    watermark = 1,
                    fullReadStartedAt = 2,
                    fullReadCursor = VnId(3),
                    fullReadAt = 4,
                    syncedAt = 5,
                )
            for (record in listOf(everyMemberNull, everyMemberSet)) {
                local.saveSyncRecord(record)

                assertEquals(record, local.syncRecord())
                assertEquals(record, local.observeSyncRecord().first())
            }
        }
}
