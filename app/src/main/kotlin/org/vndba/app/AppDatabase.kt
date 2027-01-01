package org.vndba.app

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import org.vndba.data.character.CharacterBlobEntity
import org.vndba.data.character.CharacterDao
import org.vndba.data.release.ReleaseBlobEntity
import org.vndba.data.release.ReleaseDao
import org.vndba.data.vndetails.VnDetailsBlobEntity
import org.vndba.data.vndetails.VnDetailsDao
import org.vndba.data.vnlist.LabelEntity
import org.vndba.data.vnlist.ListSyncEntity
import org.vndba.data.vnlist.UlistEntity
import org.vndba.data.vnlist.UlistLabelEntity
import org.vndba.data.vnlist.VnEntity
import org.vndba.data.vnlist.VnListDao
import kotlin.coroutines.CoroutineContext

/** The schema version. It stays 1 until the release 5.0.0 (ARCH-DATA-10, lot L3 Q8). */
const val APP_DATABASE_VERSION: Int = 1

private const val DATABASE_NAME = "vndba.db"

/**
 * The only `@Database` of the app (ARCH-DEP-7). Every `@Entity` of every `:data` module is listed here: forgetting one
 * compiles in the `:data` module and fails here, which architecture test 4 catches earlier.
 */
@Database(
    entities = [
        VnEntity::class,
        UlistEntity::class,
        LabelEntity::class,
        UlistLabelEntity::class,
        ListSyncEntity::class,
        VnDetailsBlobEntity::class,
        CharacterBlobEntity::class,
        ReleaseBlobEntity::class,
    ],
    version = APP_DATABASE_VERSION,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vnListDao(): VnListDao

    abstract fun vnDetailsDao(): VnDetailsDao

    abstract fun characterDao(): CharacterDao

    abstract fun releaseDao(): ReleaseDao
}

/**
 * The builder and the driver live here, never in a `:data` module (ARCH-DATA-4). The bundled driver is mandatory, and
 * the queries run on [queryContext], the injected IO dispatcher (ARCH-STATE-18). A release build never recreates the
 * database by itself (ARCH-DATA-10): the destructive fallback is for debug builds only, and acts only when the stored
 * version differs from [APP_DATABASE_VERSION].
 */
fun buildAppDatabase(
    context: Context,
    isDebug: Boolean,
    queryContext: CoroutineContext,
): AppDatabase =
    Room
        .databaseBuilder<AppDatabase>(context, DATABASE_NAME)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(queryContext)
        .apply { if (isDebug) fallbackToDestructiveMigration(dropAllTables = true) }
        .build()
