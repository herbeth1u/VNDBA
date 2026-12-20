package org.vndba.support.vndbclient

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.vndba.core.info.AppInfo
import org.vndba.core.network.HttpLogLevel
import org.vndba.core.network.HttpLogSink
import org.vndba.core.network.HttpLogging
import org.vndba.core.network.createOkHttpClient
import kotlin.time.Duration

/** The name under which the `OkHttpClient` of the VNDB client is registered (ADR 0016, ADR 0022). */
const val VNDB_OKHTTP_CLIENT: String = "vndb"

/**
 * The Koin module of the VNDB client. Nothing here makes a request when it is created (`PROD-7`). Telemetry lot T5
 * replaces the binding of [VndbClientSettings] by one that reads the remote configuration.
 *
 * The `User-Agent` is `VNDBA/` followed by `versionName` and nothing else (`API-OVR-8`). `HttpLogSink` must be bound
 * by the app; it is read in debug builds only.
 */
val vndbClientModule: Module =
    module {
        single { VndbConfig() }
        single { VndbClientSettings() }
        single(named(VNDB_OKHTTP_CLIENT)) {
            // The timeouts of `VndbClientSettings` are carried by the Ktor plugin; the call timeout of the client is
            // zero (none), so that the plugin's own request timeout is the only one.
            createOkHttpClient(
                userAgent = "VNDBA/${get<AppInfo>().versionName}",
                callTimeout = Duration.ZERO,
            )
        }
        single {
            val logging =
                if (get<AppInfo>().isDebug) {
                    HttpLogging(HttpLogLevel.Headers, setOf("Authorization"), get<HttpLogSink>())
                } else {
                    null
                }
            createVndbApi(
                okHttpClient = get(named(VNDB_OKHTTP_CLIENT)),
                errorReporter = get(),
                config = get(),
                settings = get(),
                logging = logging,
            )
        }
    }
