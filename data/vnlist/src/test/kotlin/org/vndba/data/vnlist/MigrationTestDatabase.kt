package org.vndba.data.vnlist

import androidx.room3.AutoMigration
import androidx.room3.ColumnInfo
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.RoomDatabase

/**
 * The one table of the migration test database. It exists to prove the tooling of a migration (lot L3, step 9), not
 * to model data: version 1 has `id` and `name`, version 2 adds `note` and version 3 adds `score`.
 */
@Entity(tableName = "migration_probe")
data class MigrationProbe(
    @PrimaryKey val id: Int,
    val name: String,
    // A NOT NULL column added by an AutoMigration needs a default value (hypothesis H7).
    @ColumnInfo(defaultValue = "''") val note: String = "",
    @ColumnInfo(defaultValue = "0") val score: Int = 0,
)

/**
 * A database that exists only in the tests of this module; the real `@Database` lives in `:app`. Its schema files
 * `1.json`, `2.json` and `3.json` are exported to `data/vnlist/schemas/` and read by `MigrationTestHelper`. Version 3
 * has no `AutoMigration` from 2: the test supplies a manual `Migration(2, 3)`.
 */
@Database(
    entities = [MigrationProbe::class],
    version = 3,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class MigrationTestDatabase : RoomDatabase()
