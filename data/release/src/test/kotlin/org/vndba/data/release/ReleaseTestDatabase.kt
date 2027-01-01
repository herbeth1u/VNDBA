package org.vndba.data.release

import androidx.room3.Database
import androidx.room3.RoomDatabase

/** A small database that exists only in the tests of this module; the real `@Database` lives in `:app`. */
@Database(
    entities = [ReleaseBlobEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ReleaseTestDatabase : RoomDatabase() {
    abstract fun releaseDao(): ReleaseDao
}
