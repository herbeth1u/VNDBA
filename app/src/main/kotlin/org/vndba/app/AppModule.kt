package org.vndba.app

import android.util.Log
import com.google.crypto.tink.Aead
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.common.DefaultAppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.posthog.PostHogOptions
import org.vndba.core.logging.posthog.postHogModule
import org.vndba.core.network.HttpLogSink
import org.vndba.data.character.CharacterDao
import org.vndba.data.release.ReleaseDao
import org.vndba.data.vndetails.VnDetailsDao
import org.vndba.data.vnlist.VnListDao
import org.vndba.domain.telemetry.telemetryDomainModule
import org.vndba.domain.vnlist.vnListDomainModule
import org.vndba.feature.explore.exploreFeatureModule
import org.vndba.feature.login.loginFeatureModule
import org.vndba.feature.preferences.preferencesFeatureModule
import org.vndba.feature.search.searchFeatureModule
import org.vndba.feature.settings.settingsFeatureModule
import org.vndba.feature.vndetails.vnDetailsFeatureModule
import org.vndba.feature.vnlist.vnListFeatureModule
import org.vndba.feature.welcome.welcomeFeatureModule
import java.time.Clock

/** Provides the database and its DAOs. `:app` owns the database, so the DAOs are provided here (ARCH-DATA-4). */
val databaseModule =
    module {
        single<AppDatabase> {
            buildAppDatabase(androidContext(), get<AppInfo>().isDebug, get<AppDispatchers>().io)
        }
        single<VnListDao> { get<AppDatabase>().vnListDao() }
        single<VnDetailsDao> { get<AppDatabase>().vnDetailsDao() }
        single<CharacterDao> { get<AppDatabase>().characterDao() }
        single<ReleaseDao> { get<AppDatabase>().releaseDao() }
    }

/**
 * The state of the whole app, its dispatchers, its clock, its `AppInfo`, the [Aead] of the session file (ADR 0025), the
 * one [ErrorReporter] (ADR 0020, ADR 0021), the PostHog project (`TEL-10`), the [SystemNightMode] (ADR 0031) and the
 * sink of the HTTP log.
 * `vndbClientModule` reads the sink in debug builds only, at the level `Headers` at most, with the `Authorization`
 * header sanitized (`API-CLI-12`).
 */
val appStateModule =
    module {
        single<AppDispatchers> { DefaultAppDispatchers }
        single<Clock> { Clock.systemUTC() }
        single<AppInfo> { AndroidAppInfo(androidContext()) }
        single<Aead> { AndroidKeystoreAead() }
        // Koin does not inject a `List` by itself: `getAll()` gathers every bound `Analytics` backend.
        single<ErrorReporter> { AppErrorReporter(appInfo = get(), analytics = getAll()) }
        single { PostHogOptions(token = BuildConfig.POSTHOG_TOKEN) }
        single<HttpLogSink> { HttpLogSink { message -> Log.d("VNDBA-http", message) } }
        single<SystemNightMode> { AndroidSystemNightMode(androidContext()) }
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
            vnDetailsFeatureModule,
            searchFeatureModule,
            exploreFeatureModule,
            settingsFeatureModule,
            preferencesFeatureModule,
            loginFeatureModule,
            welcomeFeatureModule,
            vnListDomainModule,
            telemetryDomainModule,
            postHogModule,
        )
    }
