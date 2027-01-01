package org.vndba.data.character

import androidx.room3.Database
import androidx.room3.RoomDatabase

/** A small database that exists only in the tests of this module; the real `@Database` lives in `:app`. */
@Database(
    entities = [CharacterBlobEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CharacterTestDatabase : RoomDatabase() {
    abstract fun characterDao(): CharacterDao
}
