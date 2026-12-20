package org.vndba.app

import android.util.Log
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.common.DefaultAppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.network.HttpLogSink
import org.vndba.data.session.sessionDataModule
import org.vndba.data.stats.statsDataModule
import org.vndba.data.vncards.vnCardsDataModule
import org.vndba.data.vndetails.vnDetailsDataModule
import org.vndba.data.vnlist.VnListDao
import org.vndba.data.vnlist.vnListDataModule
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

/**
 * The state of the whole app, its dispatchers, its `AppInfo`, the one [ErrorReporter] (ADR 0020, ADR 0021) and the sink
 * of the HTTP log. `vndbClientModule` reads the sink in debug builds only, at the level `Headers` at most, with the
 * `Authorization` header sanitized (`API-CLI-12`).
 */
val appStateModule =
    module {
        single<AppDispatchers> { DefaultAppDispatchers }
        single<AppInfo> { AndroidAppInfo(androidContext()) }
        // Koin does not inject a `List` by itself: `getAll()` gathers every bound `Analytics` backend (none yet).
        single<ErrorReporter> { AppErrorReporter(appInfo = get(), analytics = getAll()) }
        single<HttpLogSink> { HttpLogSink { message -> Log.d("VNDBA-http", message) } }
        viewModelOf(::AppViewModel)
    }

/**
 * The root Koin module. `:app` includes only the top-level modules of the others (ARCH-MOD-9); each Gradle module
 * owns one Koin module and `includes` what it needs.
 *
 * The five data modules are included here until the feature lots include them (session: L4, vn list: L5, vn details:
 * L8, vn cards: L11, stats: L13). None of them makes a request when it is created (`PROD-7`).
 */
val appModule =
    module {
        includes(
            appStateModule,
            databaseModule,
            sessionDataModule,
            statsDataModule,
            vnCardsDataModule,
            vnDetailsDataModule,
            vnListDataModule,
            vnListFeatureModule,
            searchFeatureModule,
            exploreFeatureModule,
            settingsFeatureModule,
        )
    }
