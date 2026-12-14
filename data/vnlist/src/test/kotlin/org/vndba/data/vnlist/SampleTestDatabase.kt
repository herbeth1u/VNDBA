package org.vndba.data.vnlist

import androidx.room3.Database
import androidx.room3.RoomDatabase

/** A small database that exists only in the tests of this module; the real `@Database` lives in `:app`. */
@Database(
    entities = [SampleVnEntity::class, SampleLabelEntity::class, SampleVnLabelEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class SampleTestDatabase : RoomDatabase() {
    abstract fun vnListDao(): VnListDao
}
