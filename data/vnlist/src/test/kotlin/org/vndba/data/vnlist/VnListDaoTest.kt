package org.vndba.data.vnlist

import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

/**
 * Architecture test 14: the DAOs run on a small database of the module, with the bundled driver (ARCH-DATA-5). The
 * reactivity tests (`ARCH-DATA-8`, `L3-I8`) collect on a real dispatcher, because Room runs its queries on its own
 * context, and wait for the emission that they expect with a timeout.
 */
class VnListDaoTest {
    private lateinit var database: ListTestDatabase
    private lateinit var dao: VnListDao

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder<ListTestDatabase>()
                .setDriver(BundledSQLiteDriver())
                .build()
        dao = database.vnListDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun vn(
        id: Int,
        title: String = "VN $id",
    ) = VnEntity(
        id = id,
        title = title,
        alttitle = null,
        olang = null,
        imageThumbnail = null,
        imageWidth = null,
        imageHeight = null,
        imageSexual = null,
        imageViolence = null,
        released = null,
        length = null,
        lengthMinutes = null,
        lengthVotes = null,
        rating = null,
        votecount = null,
    )

    private fun ulist(
        id: Int,
        lastmod: Long = id.toLong(),
        vote: Int? = null,
    ) = UlistEntity(vnId = id, added = 1, lastmod = lastmod, voted = null, vote = vote, notes = null)

    private suspend fun save(
        ids: List<Int>,
        links: List<UlistLabelEntity> = emptyList(),
    ) = dao.saveEntries(ids.map { vn(it) }, ids.map { ulist(it) }, links)

    private suspend fun scalar(sql: String): Long =
        database.useReaderConnection { connection ->
            connection.usePrepared(sql) {
                it.step()
                it.getLong(0)
            }
        }

    private suspend fun tableSql(name: String): String? =
        database.useReaderConnection { connection ->
            connection.usePrepared("SELECT sql FROM sqlite_master WHERE type = 'table' AND name = '$name'") {
                if (it.step()) it.getText(0) else null
            }
        }

    /** Collects [flow] on a real dispatcher and waits, with a timeout, for an emission that satisfies a predicate. */
    private class Emissions<T>(
        private val channel: Channel<T>,
    ) {
        suspend fun awaitMatching(predicate: (T) -> Boolean): T =
            withContext(Dispatchers.Default) {
                withTimeout(EMISSION_TIMEOUT) {
                    var value = channel.receive()
                    while (!predicate(value)) value = channel.receive()
                    value
                }
            }
    }

    private fun <T> TestScope.collecting(flow: Flow<T>): Emissions<T> {
        val channel = Channel<T>(Channel.UNLIMITED)
        backgroundScope.launch(Dispatchers.Default) { flow.collect { channel.send(it) } }
        return Emissions(channel)
    }

    @Test
    fun ulistLabelIsWithoutRowId() =
        runTest {
            val sql = tableSql("ulist_label")
            assertNotNull("ulist_label must exist", sql)
            assertTrue("expected WITHOUT ROWID in: $sql", sql!!.contains("WITHOUT ROWID", ignoreCase = true))
        }

    @Test
    fun observeCardsReEmitsAfterAWriteToEachTable() =
        runTest {
            val cards = collecting(dao.observeCards())
            save(listOf(1))
            cards.awaitMatching { rows -> rows.map { it.title } == listOf("VN 1") }

            dao.upsertVns(listOf(vn(1, "Renamed")))
            cards.awaitMatching { rows -> rows.map { it.title } == listOf("Renamed") }

            dao.upsertUlist(listOf(ulist(1, vote = 90)))
            cards.awaitMatching { rows -> rows.map { it.vote } == listOf(90) }

            dao.insertUlistLabels(listOf(UlistLabelEntity(vnId = 1, labelId = 11)))
            cards.awaitMatching { rows -> rows.map { it.labelIds } == listOf("11") }
        }

    @Test
    fun observeLabelsReEmitsAfterAWriteToEachTable() =
        runTest {
            save(listOf(1))
            val labels = collecting(dao.observeLabels())

            dao.upsertLabels(listOf(LabelEntity(id = 11, isPrivate = false, label = "Custom")))
            labels.awaitMatching { rows -> rows.map { it.id to it.entryCount } == listOf(11 to 0) }

            dao.insertUlistLabels(listOf(UlistLabelEntity(vnId = 1, labelId = 11)))
            labels.awaitMatching { rows -> rows.map { it.id to it.entryCount } == listOf(11 to 1) }
        }

    @Test
    fun noRowIsOrphanedAfterDeleteAndClear() =
        runTest {
            val ids = (1..6).toList()
            dao.upsertLabels(listOf(LabelEntity(1, isPrivate = false, label = "Playing")))
            save(ids, ids.map { UlistLabelEntity(it, 1) })

            dao.deleteEntries(listOf(2, 5))

            assertEquals(0, scalar("SELECT COUNT(*) FROM vn WHERE id NOT IN (SELECT vn_id FROM ulist)"))
            assertEquals(0, scalar("SELECT COUNT(*) FROM ulist_label WHERE vn_id NOT IN (SELECT vn_id FROM ulist)"))
            assertEquals(listOf(1, 3, 4, 6), dao.entryIds())

            dao.clearList()

            for (table in listOf("vn", "ulist", "label", "ulist_label")) {
                assertEquals("$table must be empty", 0, scalar("SELECT COUNT(*) FROM $table"))
            }
        }

    @Test
    fun observeCardsJoinsLabelIdsAndOrdersById() =
        runTest {
            dao.saveEntries(
                vns = listOf(vn(3), vn(1), vn(2)),
                entries = listOf(ulist(3), ulist(1), ulist(2)),
                links = listOf(UlistLabelEntity(2, 11), UlistLabelEntity(2, 1)),
            )
            val cards = collecting(dao.observeCards())

            val rows = cards.awaitMatching { it.size == 3 }

            assertEquals(listOf(1, 2, 3), rows.map { it.id })
            assertNull(rows[0].labelIds)
            assertEquals(setOf("1", "11"), rows[1].labelIds!!.split(',').toSet())
            assertNull(rows[2].labelIds)
        }

    @Test
    fun observeEntryFollowsOneEntry() =
        runTest {
            save(listOf(2), listOf(UlistLabelEntity(2, 1)))
            val entry = collecting(dao.observeEntry(1))
            entry.awaitMatching { it == null }

            dao.saveEntries(
                vns = listOf(vn(1)),
                entries = listOf(ulist(1, vote = 87).copy(notes = "A note")),
                links = listOf(UlistLabelEntity(1, 11), UlistLabelEntity(1, 2)),
            )
            val row = entry.awaitMatching { it != null }!!
            assertEquals(87, row.vote)
            assertEquals("A note", row.notes)
            assertEquals(setOf("2", "11"), row.labelIds!!.split(',').toSet())

            dao.insertUlistLabels(listOf(UlistLabelEntity(1, 12)))
            entry.awaitMatching { it?.labelIds?.split(',')?.toSet() == setOf("2", "11", "12") }

            dao.deleteEntries(listOf(1))
            entry.awaitMatching { it == null }
        }

    @Test
    fun observeEntriesReadsASet() =
        runTest {
            dao.saveEntries(
                vns = listOf(vn(1), vn(2), vn(3)),
                entries = listOf(ulist(1, vote = 87).copy(notes = "A note"), ulist(2), ulist(3)),
                links = listOf(UlistLabelEntity(1, 11), UlistLabelEntity(1, 2), UlistLabelEntity(3, 5)),
            )

            // 3 is in the list and is not asked; 4 is asked and is not in the list.
            val rows = dao.observeEntries(listOf(1, 2, 4)).first().associateBy { it.vnId }

            assertEquals(setOf(1, 2), rows.keys)
            assertEquals(87, rows.getValue(1).vote)
            assertEquals("A note", rows.getValue(1).notes)
            assertEquals(
                setOf("2", "11"),
                rows
                    .getValue(1)
                    .labelIds!!
                    .split(',')
                    .toSet(),
            )
            assertNull(rows.getValue(2).labelIds)
        }

    @Test
    fun deleteEntriesWorksAboveOneChunk() =
        runTest {
            val ids = (1..1_201).toList()
            save(ids, ids.map { UlistLabelEntity(it, 10) })
            assertEquals(1_201, dao.entryCount())

            dao.deleteEntries(ids)

            assertEquals(0, dao.entryCount())
            assertEquals(0, scalar("SELECT COUNT(*) FROM vn"))
            assertEquals(0, scalar("SELECT COUNT(*) FROM ulist_label"))
        }

    @Test
    fun replaceLabelsKeepsExactlyTheGivenIds() =
        runTest {
            fun label(id: Int) = LabelEntity(id, isPrivate = false, label = "L$id")

            suspend fun ids(): List<Long> {
                val count = scalar("SELECT COUNT(*) FROM label")
                return (0 until count).map { index ->
                    scalar("SELECT id FROM label ORDER BY id LIMIT 1 OFFSET $index")
                }
            }

            dao.replaceLabels(listOf(label(1), label(2)))
            assertEquals(listOf(1L, 2L), ids())

            dao.replaceLabels(listOf(label(2), label(3)))
            assertEquals(listOf(2L, 3L), ids())

            dao.replaceLabels(emptyList())
            assertEquals(emptyList<Long>(), ids())
        }

    private fun record(watermark: Long) =
        ListSyncEntity(
            id = LIST_SYNC_ROW_ID,
            ownerId = "u1",
            listRead = true,
            watermark = watermark,
            fullReadStartedAt = null,
            fullReadCursor = null,
            fullReadAt = null,
            syncedAt = null,
        )

    /** One page of a full read that holds [ids], for the ids greater than [after] and at most [through]. */
    private suspend fun savePage(
        ids: List<Int>,
        after: Int,
        through: Int,
    ) = dao.saveFullReadPage(ids.map { vn(it) }, ids.map { ulist(it) }, ids.map { UlistLabelEntity(it, 1) }, after, through, record(1))

    private suspend fun assertNoOrphan() {
        assertEquals(0, scalar("SELECT COUNT(*) FROM vn WHERE id NOT IN (SELECT vn_id FROM ulist)"))
        assertEquals(0, scalar("SELECT COUNT(*) FROM ulist_label WHERE vn_id NOT IN (SELECT vn_id FROM ulist)"))
    }

    @Test
    fun aFullReadPageRemovesOnlyInsideItsRange() =
        runTest {
            val ids = (1..10).toList()
            save(ids, ids.map { UlistLabelEntity(it, 1) })

            // The bound 3 is outside the range and stays; the bound 7 is inside and goes.
            savePage(listOf(4, 6), after = 3, through = 7)
            assertEquals(listOf(1, 2, 3, 4, 6, 8, 9, 10), dao.entryIds())
            assertNoOrphan()

            savePage(emptyList(), after = 3, through = 6)
            assertEquals("an empty page removes the whole range", listOf(1, 2, 3, 8, 9, 10), dao.entryIds())
            assertNoOrphan()

            savePage(listOf(9), after = 8, through = Int.MAX_VALUE)
            assertEquals("up to the end", listOf(1, 2, 3, 8, 9), dao.entryIds())
            assertNoOrphan()
        }

    @Test
    fun theRecordIsWrittenWithTheRows() =
        runTest {
            val records = collecting(dao.observeSyncRecord())
            records.awaitMatching { it == null }

            dao.saveRecentEntries(listOf(vn(1)), listOf(ulist(1)), listOf(UlistLabelEntity(1, 1)), record(10))
            records.awaitMatching { it == record(10) }
            assertEquals(listOf(1), dao.entryIds())

            dao.saveFullReadPage(listOf(vn(2)), listOf(ulist(2)), emptyList(), afterId = 1, throughId = 2, record = record(20))
            records.awaitMatching { it == record(20) }
            assertEquals(listOf(1, 2), dao.entryIds())
            assertEquals(record(20), dao.syncRecord())
            assertEquals("the second record replaces the first", 1, scalar("SELECT COUNT(*) FROM list_sync"))
        }

    @Test
    fun labelZeroCountsTheEntriesWithoutALabelOtherThanVoted() =
        runTest {
            dao.upsertLabels(listOf(0, 1, 7).map { LabelEntity(it, isPrivate = false, label = "L$it") })
            val links = mapOf(1 to emptyList(), 2 to listOf(7), 3 to listOf(1), 4 to listOf(1, 7), 5 to listOf(12))
            save(links.keys.toList(), links.flatMap { (vnId, labels) -> labels.map { UlistLabelEntity(vnId, it) } })

            val rows = collecting(dao.observeLabels()).awaitMatching { it.size == 3 }

            assertEquals(mapOf(0 to 2, 1 to 2, 7 to 2), rows.associate { it.id to it.entryCount })
        }

    @Test
    fun clearListEmptiesTheFiveTables() =
        runTest {
            dao.upsertLabels(listOf(LabelEntity(1, isPrivate = false, label = "Playing")))
            dao.saveRecentEntries(listOf(vn(1)), listOf(ulist(1)), listOf(UlistLabelEntity(1, 1)), record(10))
            val tables = listOf("vn", "ulist", "label", "ulist_label", "list_sync")
            for (table in tables) assertEquals("$table must hold a row", 1, scalar("SELECT COUNT(*) FROM $table"))

            dao.clearList()

            for (table in tables) assertEquals("$table must be empty", 0, scalar("SELECT COUNT(*) FROM $table"))
        }

    @Test
    fun entryCountFollowsTheRows() =
        runTest {
            assertEquals(0, dao.entryCount())
            assertEquals(emptyList<Int>(), dao.entryIds())

            dao.saveEntries(
                vns = listOf(vn(7), vn(4)),
                entries = listOf(ulist(7), ulist(4)),
                links = emptyList(),
            )

            assertEquals(2, dao.entryCount())
            assertEquals(listOf(4, 7), dao.entryIds())
        }

    private companion object {
        val EMISSION_TIMEOUT = 10.seconds
    }
}
