package org.vndba.app

import android.content.pm.ApplicationInfo
import android.util.Log
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.vndba.core.logging.ErrorReporter
import org.vndba.data.vnlist.VnListDao
import org.vndba.feature.explore.exploreFeatureModule
import org.vndba.feature.search.searchFeatureModule
import org.vndba.feature.settings.settingsFeatureModule
import org.vndba.feature.vnlist.vnListFeatureModule

/** Provides the database and its DAOs. `:app` owns the database, so the DAOs are provided here (ARCH-DATA-4). */
val databaseModule =
    module {
        single<AppDatabase> { buildAppDatabase(androidContext()) }
        single<VnListDao> { get<AppDatabase>().vnListDao() }
    }

private const val LOG_TAG = "VNDBA"

/** The state of the whole app and the one [ErrorReporter] of the app (ADR 0020). */
val appStateModule =
    module {
        single<ErrorReporter> {
            AppErrorReporter(
                isDebug = (androidContext().applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0,
                logLocally = { Log.e(LOG_TAG, "Reported error", it) },
            )
        }
        viewModelOf(::AppViewModel)
    }

/**
 * The root Koin module. `:app` includes only the top-level modules of the others (ARCH-MOD-9); each Gradle module
 * owns one Koin module and `includes` what it needs.
 */
val appModule =
    module {
        includes(
            appStateModule,
            databaseModule,
            vnListFeatureModule,
            searchFeatureModule,
            exploreFeatureModule,
            settingsFeatureModule,
        )
    }
