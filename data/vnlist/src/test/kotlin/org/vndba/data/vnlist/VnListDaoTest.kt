package org.vndba.data.vnlist

import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Architecture test 14: the DAOs run on a small database of the module, with the bundled driver (ARCH-DATA-5). */
class VnListDaoTest {
    private lateinit var database: SampleTestDatabase

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder<SampleTestDatabase>()
                .setDriver(BundledSQLiteDriver())
                .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun junctionTableIsWithoutRowId() =
        runTest {
            val sql = tableSql("sample_vn_label")
            assertNotNull("sample_vn_label must exist", sql)
            assertTrue("expected WITHOUT ROWID in: $sql", sql!!.contains("WITHOUT ROWID", ignoreCase = true))
        }

    @Test
    fun observesTheVnsSortedByTitle() =
        runTest {
            val dao = database.vnListDao()
            dao.insertVns(listOf(SampleVnEntity("v2", "Beta"), SampleVnEntity("v1", "Alpha")))
            assertEquals(listOf("v1", "v2"), dao.observeVns().first().map { it.id })
        }

    @Test
    fun findsTheVnsOfALabelThroughTheJunctionTable() =
        runTest {
            val dao = database.vnListDao()
            dao.insertVns(listOf(SampleVnEntity("v1", "Alpha"), SampleVnEntity("v2", "Beta")))
            dao.insertLabels(listOf(SampleLabelEntity(1, "Playing")))
            dao.insertLinks(listOf(SampleVnLabelEntity("v2", 1)))
            assertEquals(listOf("v2"), dao.vnsWithLabel(1).map { it.id })
        }

    @Test
    fun repositoryExposesTitlesOnly() =
        runTest {
            val repository = VnListRepository(VnListDataSource(database.vnListDao()))
            repository.add("v1", "Alpha")
            assertEquals(listOf("Alpha"), repository.observeTitles().first())
        }

    private suspend fun tableSql(name: String): String? =
        database.useReaderConnection { connection ->
            connection.usePrepared("SELECT sql FROM sqlite_master WHERE type = 'table' AND name = '$name'") {
                if (it.step()) it.getText(0) else null
            }
        }
}
