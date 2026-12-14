package org.vndba.app

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import org.vndba.data.vnlist.SampleLabelEntity
import org.vndba.data.vnlist.SampleVnEntity
import org.vndba.data.vnlist.SampleVnLabelEntity
import org.vndba.data.vnlist.VnListDao

/**
 * The only `@Database` of the app (ARCH-DEP-7). Every `@Entity` of every `:data` module is listed here: forgetting one
 * compiles in the `:data` module and fails here, which architecture test 4 catches earlier.
 */
@Database(
    entities = [SampleVnEntity::class, SampleLabelEntity::class, SampleVnLabelEntity::class],
    version = 1,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vnListDao(): VnListDao
}

private const val DATABASE_NAME = "vndba.db"

/** The builder and the driver live here, never in a `:data` module (ARCH-DATA-4). The bundled driver is mandatory. */
fun buildAppDatabase(context: Context): AppDatabase =
    Room
        .databaseBuilder<AppDatabase>(context, DATABASE_NAME)
        .setDriver(BundledSQLiteDriver())
        .build()
