package org.vndba.data.character

import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** The DAO of the cache, on a small database of the module with the bundled driver (ARCH-DATA-5). */
class CharacterDaoTest {
    private lateinit var database: CharacterTestDatabase
    private lateinit var dao: CharacterDao

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder<CharacterTestDatabase>()
                .setDriver(BundledSQLiteDriver())
                .build()
        dao = database.characterDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun blob(
        ownerId: Int,
        accessedAt: Long = 1L,
        kind: Int = 0,
        body: ByteArray = byteArrayOf(1, 2, 3),
    ) = CharacterBlobEntity(
        kind = kind,
        ownerId = ownerId,
        format = 1,
        layoutHash = "0123456789abcdef",
        fetchedAt = 1_000L,
        lastAccessedAt = accessedAt,
        body = body,
    )

    /** The owners of the rows of [kind], in order. */
    private suspend fun owners(kind: Int = 0): List<Int> = (1..9).filter { dao.blob(kind, it) != null }

    private suspend fun sqlOfTheTable(): String =
        database.useReaderConnection { connection ->
            connection.usePrepared("SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'character_blob'") { statement ->
                check(statement.step()) { "No table character_blob" }
                statement.getText(0)
            }
        }

    @Test
    fun everyQuery() =
        runTest {
            assertNull(dao.blob(0, 1))
            assertNull(dao.observeBlob(0, 1).first())

            // `upsert` replaces the row of its key, and the kind is a part of the key.
            dao.upsert(blob(1))
            dao.upsert(blob(1, accessedAt = 5L, body = byteArrayOf(4)))
            dao.upsert(blob(1, kind = 1))
            val stored = dao.blob(0, 1)!!
            assertEquals(listOf(0, 1, 1), listOf(stored.kind, stored.ownerId, stored.format))
            assertEquals("0123456789abcdef", stored.layoutHash)
            assertEquals(listOf(1_000L, 5L), listOf(stored.fetchedAt, stored.lastAccessedAt))
            assertArrayEquals(byteArrayOf(4), stored.body)
            assertArrayEquals(byteArrayOf(4), dao.observeBlob(0, 1).first()!!.body)
            assertArrayEquals(byteArrayOf(1, 2, 3), dao.blob(1, 1)!!.body)

            // `touch` moves the access time of its row only, and creates none.
            dao.touch(0, 1, now = 9L)
            dao.touch(0, 2, now = 9L)
            assertEquals(9L, dao.blob(0, 1)!!.lastAccessedAt)
            assertEquals(1L, dao.blob(1, 1)!!.lastAccessedAt)
            assertEquals(listOf(1), owners())

            dao.delete(0, 1)
            assertEquals(emptyList<Int>(), owners())
            assertEquals(listOf(1), owners(kind = 1))

            dao.upsert(blob(2))
            dao.deleteAll()
            assertEquals(emptyList<Int>(), owners() + owners(kind = 1))
        }

    @Test
    fun trimKeepsTheMostRecentlyAccessedRowsOfItsKind() =
        runTest {
            dao.upsert(blob(1, accessedAt = 7L))
            dao.upsert(blob(2, accessedAt = 5L))
            dao.upsert(blob(3, accessedAt = 5L))
            dao.upsert(blob(4, accessedAt = 1L))
            for (id in 1..4) dao.upsert(blob(id, accessedAt = 1L, kind = 1))

            dao.trim(kind = 0, keptOwnerId = 1, ceiling = 4)
            assertEquals(listOf(1, 2, 3, 4), owners())

            // On a tie, the highest `owner_id` stays.
            dao.trim(kind = 0, keptOwnerId = 1, ceiling = 2)
            assertEquals(listOf(1, 3), owners())
            assertEquals("the other kind keeps its rows", listOf(1, 2, 3, 4), owners(kind = 1))
        }

    @Test
    fun storeWritesThenTrimsItsKind() =
        runTest {
            dao.store(blob(1, accessedAt = 1L), ceiling = 2)
            dao.store(blob(2, accessedAt = 2L), ceiling = 2)
            dao.store(blob(3, accessedAt = 1L, kind = 1), ceiling = 2)
            assertEquals(listOf(1, 2), owners())

            // Row 1 was read again, so row 2 is the oldest.
            dao.touch(0, 1, now = 3L)
            dao.store(blob(4, accessedAt = 4L), ceiling = 2)

            assertEquals(listOf(1, 4), owners())
            assertEquals(listOf(3), owners(kind = 1))
        }

    /** The clock of the device was moved back, or the access times are equal (ARCH-DATA-19). */
    @Test
    fun theRowJustWrittenIsNeverEvicted() =
        runTest {
            dao.store(blob(2, accessedAt = 1_000L), ceiling = 2)
            dao.store(blob(3, accessedAt = 1_001L), ceiling = 2)

            dao.store(blob(1, accessedAt = 1L), ceiling = 2)
            assertEquals(listOf(1, 3), owners())

            dao.deleteAll()
            for (id in listOf(2, 3, 1)) dao.store(blob(id, accessedAt = 5L), ceiling = 2)
            assertEquals(listOf(1, 3), owners())
        }

    @Test
    fun theTableKeepsItsRowid() =
        runTest {
            assertFalse(sqlOfTheTable().contains("WITHOUT ROWID", ignoreCase = true))
        }

    @Test
    fun aLargeBlobRoundTrips() =
        runTest {
            val body = ByteArray(5_000_000) { (it % 251).toByte() }

            dao.store(blob(1, body = body), ceiling = 100)

            assertArrayEquals(body, dao.blob(0, 1)!!.body)
        }
}
