package org.vndba.data.vndetails

import androidx.room3.Database
import androidx.room3.RoomDatabase

/** A small database that exists only in the tests of this module; the real `@Database` lives in `:app`. */
@Database(
    entities = [VnDetailsBlobEntity::class, VnDetailsAccessEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class DetailsTestDatabase : RoomDatabase() {
    abstract fun vnDetailsDao(): VnDetailsDao
}
