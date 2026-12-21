package org.vndba.data.vnlist

import androidx.room3.migration.Migration
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.file.Files
import java.nio.file.Path

/**
 * Proves the tooling of a migration on a test database (L3-I20): an `AutoMigration` and a manual `Migration` both
 * validate against the exported schema files. It does not test a migration of the real `AppDatabase`, which has none
 * until the release 5.0.0 (README, open points).
 */
class MigrationMechanismTest {
    private fun helper() =
        MigrationTestHelper(
            Path.of("schemas"),
            Files.createTempFile("migration", ".db"),
            BundledSQLiteDriver(),
            MigrationTestDatabase::class,
            { MigrationTestDatabase_Impl() },
        )

    @Test
    fun autoMigrationOneToTwoValidates() =
        runTest {
            val helper = helper()
            helper.createDatabase(1).use { connection ->
                connection.execSQL("INSERT INTO migration_probe (id, name) VALUES (1, 'a')")
            }

            val migrated = helper.runMigrationsAndValidate(2, emptyList())

            migrated.use { connection -> assertEquals(listOf("a" to ""), readNameAndNote(connection)) }
        }

    @Test
    fun manualMigrationTwoToThreeValidates() =
        runTest {
            val helper = helper()
            helper.createDatabase(2).use { connection ->
                connection.execSQL("INSERT INTO migration_probe (id, name, note) VALUES (1, 'a', 'n')")
            }
            val twoToThree =
                Migration(2, 3) { connection ->
                    connection.execSQL("ALTER TABLE migration_probe ADD COLUMN score INTEGER NOT NULL DEFAULT 0")
                }

            val migrated = helper.runMigrationsAndValidate(3, listOf(twoToThree))

            migrated.use { connection ->
                connection.prepare("SELECT name, score FROM migration_probe").use { statement ->
                    assertEquals(true, statement.step())
                    assertEquals("a", statement.getText(0))
                    assertEquals(0L, statement.getLong(1))
                }
            }
        }

    private fun readNameAndNote(connection: SQLiteConnection): List<Pair<String, String>> =
        connection.prepare("SELECT name, note FROM migration_probe").use { statement ->
            buildList {
                while (statement.step()) {
                    add(statement.getText(0) to statement.getText(1))
                }
            }
        }
}
