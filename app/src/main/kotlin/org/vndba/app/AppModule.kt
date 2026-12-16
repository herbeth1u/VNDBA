package org.vndba.app

import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.common.DefaultAppDispatchers
import org.vndba.core.info.AppInfo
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

/** The state of the whole app, its dispatchers, its `AppInfo` and the one [ErrorReporter] of the app (ADR 0020, 0021). */
val appStateModule =
    module {
        single<AppDispatchers> { DefaultAppDispatchers }
        single<AppInfo> { AndroidAppInfo(androidContext()) }
        // Koin does not inject a `List` by itself: `getAll()` gathers every `Analytics` backend that is bound (none yet).
        single<ErrorReporter> { AppErrorReporter(appInfo = get(), analytics = getAll()) }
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
