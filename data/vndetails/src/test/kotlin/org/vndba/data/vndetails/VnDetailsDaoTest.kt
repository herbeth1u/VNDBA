package org.vndba.data.vndetails

import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** The DAO of the details cache, on a small database of the module with the bundled driver (ARCH-DATA-5). */
class VnDetailsDaoTest {
    private lateinit var database: DetailsTestDatabase
    private lateinit var dao: VnDetailsDao

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder<DetailsTestDatabase>()
                .setDriver(BundledSQLiteDriver())
                .build()
        dao = database.vnDetailsDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun blob(
        vnId: Int,
        section: Int = 0,
        body: ByteArray = byteArrayOf(1, 2, 3),
    ) = VnDetailsBlobEntity(vnId, section, format = 1, layoutHash = "0123456789abcdef", fetchedAt = 1_000L, body = body)

    private suspend fun sqlOf(table: String): String =
        database.useReaderConnection { connection ->
            connection.usePrepared("SELECT sql FROM sqlite_master WHERE type = 'table' AND name = '$table'") { statement ->
                check(statement.step()) { "No table $table" }
                statement.getText(0)
            }
        }

    @Test
    fun detailsTablesKeepTheirRowid() =
        runTest {
            assertFalse(sqlOf("vn_details_blob").contains("WITHOUT ROWID", ignoreCase = true))
            assertFalse(sqlOf("vn_details_access").contains("WITHOUT ROWID", ignoreCase = true))
        }

    @Test
    fun theCeilingEvictsTheLeastRecentlyAccessed() =
        runTest {
            for (id in 1..101) {
                dao.store(blob(id, section = 0), now = id.toLong(), ceiling = 100)
                dao.store(blob(id, section = 1), now = id.toLong(), ceiling = 100)
            }

            assertEquals(100, dao.accessCount())
            assertEquals(0, dao.blobCount(1))
            assertNull(dao.blob(1, 0))
            assertNull(dao.blob(1, 1))
            assertEquals(2, dao.blobCount(101))
            assertEquals(2, dao.blobCount(2))
        }

    @Test
    fun theVnJustWrittenIsNeverEvicted() =
        runTest {
            dao.store(blob(2), now = 5L, ceiling = 2)
            dao.store(blob(3), now = 5L, ceiling = 2)

            dao.store(blob(1), now = 5L, ceiling = 2)

            assertNotNull(dao.blob(1, 0))
            assertNull(dao.blob(2, 0))
            assertNotNull(dao.blob(3, 0))
            assertEquals(2, dao.accessCount())
        }

    @Test
    fun discardKeepsTheAccessRowWhileABlobRemains() =
        runTest {
            dao.store(blob(1, section = 0), now = 1L, ceiling = 100)
            dao.store(blob(1, section = 1), now = 2L, ceiling = 100)

            dao.discard(1, 0)
            assertEquals(1, dao.accessCount())
            assertNull(dao.blob(1, 0))
            assertNotNull(dao.blob(1, 1))

            dao.discard(1, 1)
            assertEquals(0, dao.accessCount())
        }

    @Test
    fun touchOnAMissingVnCreatesNoRow() =
        runTest {
            dao.touch(42, now = 9L)

            assertEquals(0, dao.accessCount())
        }

    @Test
    fun touchMovesTheAccessTimeOfAKnownVn() =
        runTest {
            dao.store(blob(1), now = 1L, ceiling = 100)
            dao.store(blob(2), now = 2L, ceiling = 100)

            dao.touch(1, now = 3L)
            dao.store(blob(3), now = 4L, ceiling = 2)

            // VN 2 is now the least recently accessed.
            assertNull(dao.blob(2, 0))
            assertNotNull(dao.blob(1, 0))
        }

    @Test
    fun aLargeBlobRoundTrips() =
        runTest {
            val body = ByteArray(5_000_000) { (it % 251).toByte() }

            dao.store(blob(1, body = body), now = 1L, ceiling = 100)

            assertArrayEquals(body, dao.blob(1, 0)!!.body)
        }

    @Test
    fun aBlobIsUpsertedByItsKey() =
        runTest {
            dao.store(blob(1, body = byteArrayOf(1)), now = 1L, ceiling = 100)
            dao.store(blob(1, body = byteArrayOf(2)), now = 2L, ceiling = 100)

            assertArrayEquals(byteArrayOf(2), dao.blob(1, 0)!!.body)
            assertEquals(1, dao.blobCount(1))
            assertEquals(1, dao.accessCount())
        }

    @Test
    fun clearAllEmptiesBothTables() =
        runTest {
            dao.store(blob(1), now = 1L, ceiling = 100)
            dao.store(blob(2, section = 2), now = 2L, ceiling = 100)

            dao.clearAll()

            assertEquals(0, dao.accessCount())
            assertEquals(0, dao.blobCount(1))
            assertEquals(0, dao.blobCount(2))
        }
}
