package org.vndba.support.vndbtesting

import org.junit.Assume.assumeTrue
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.network.createOkHttpClient
import org.vndba.core.testing.FakeAppInfo
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.support.vndbclient.VNDB_OKHTTP_CLIENT
import org.vndba.support.vndbclient.VndbClientSettings
import org.vndba.support.vndbclient.VndbClientSettingsProvider
import kotlin.time.Duration

/**
 * The real VNDB of a contract test (`API-TEST-3`), loaded after the real Koin module. It gives only what `:app`
 * provides, the default settings, and an HTTP client with a test `User-Agent`: Koin builds the `VndbApi` with the code
 * of the app (TEST-13).
 */
fun liveVndbModule(): Module =
    module {
        single<AppInfo> { FakeAppInfo() }
        single<ErrorReporter> { RecordingErrorReporter() }
        single<VndbClientSettingsProvider> { VndbClientSettingsProvider { VndbClientSettings() } }
        single(named(VNDB_OKHTTP_CLIENT)) {
            createOkHttpClient(userAgent = "VNDBA-contract-test", callTimeout = Duration.ZERO)
        }
    }

/** The token of the environment, or a skipped test (`API-TEST-4`). It is never printed or put in a message. */
fun requireToken(): String {
    val token = System.getenv("VNDB_TOKEN")
    assumeTrue("VNDB_TOKEN is not set", !token.isNullOrBlank())
    return token
}
