package org.vndba.core.logging.posthog

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import org.vndba.core.logging.Analytics
import org.vndba.core.logging.FeatureFlagReader
import org.vndba.core.network.createOkHttpClient

/** The name under which the `OkHttpClient` of PostHog is registered (ADR 0016). */
const val POSTHOG_OKHTTP_CLIENT: String = "posthog"

/**
 * The PostHog backend. The application binds what it needs: [PostHogOptions], `TelemetrySettings`, `AppInfo` and
 * `AppDispatchers`. Creating the definitions starts nothing and reads no file (`PROD-7`).
 */
val postHogModule: Module =
    module {
        single(named(POSTHOG_OKHTTP_CLIENT)) { createOkHttpClient() }
        single {
            PostHogAnalytics(
                options = get(),
                appInfo = get(),
                settings = inject(),
                httpClient = inject(named(POSTHOG_OKHTTP_CLIENT)),
                dispatchers = get(),
            )
        } bind Analytics::class
        single<FeatureFlagReader> { PostHogFeatureFlagReader() }
    }
