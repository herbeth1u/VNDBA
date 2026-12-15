package org.vndba.app

import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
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

/**
 * The root Koin module. `:app` includes only the top-level modules of the others (ARCH-MOD-9); each Gradle module
 * owns one Koin module and `includes` what it needs.
 */
val appModule =
    module {
        includes(
            databaseModule,
            vnListFeatureModule,
            searchFeatureModule,
            exploreFeatureModule,
            settingsFeatureModule,
        )
    }
