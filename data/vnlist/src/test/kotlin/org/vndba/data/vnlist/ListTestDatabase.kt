package org.vndba.data.vnlist

import androidx.room3.Database
import androidx.room3.RoomDatabase

/** A small database that exists only in the tests of this module; the real `@Database` lives in `:app`. */
@Database(
    entities = [VnEntity::class, UlistEntity::class, LabelEntity::class, UlistLabelEntity::class, ListSyncEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ListTestDatabase : RoomDatabase() {
    abstract fun vnListDao(): VnListDao
}
