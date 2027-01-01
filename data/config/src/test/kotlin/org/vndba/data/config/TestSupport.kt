package org.vndba.data.config

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.koin.core.Koin
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.FeatureFlagReader
import org.vndba.core.testing.FakeAppInfo
import org.vndba.core.testing.TestAppDispatchers
import java.io.File

/**
 * One life of the app on the file of [directory]. At the end the application and the store are closed (`TEST-10`):
 * DataStore allows a second store on a file only after that.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal suspend fun <T> TestScope.configLife(
    directory: File,
    reporter: ErrorReporter,
    flags: FeatureFlagReader,
    block: suspend (Koin) -> T,
): T {
    val dispatchers = TestAppDispatchers(UnconfinedTestDispatcher(testScheduler))
    val storeScope = CoroutineScope(dispatchers.io + SupervisorJob())
    val application =
        koinApplication {
            modules(configDataModule)
            modules(
                module {
                    single<AppInfo> { FakeAppInfo(dataStoreDirectory = directory) }
                    single<AppDispatchers> { dispatchers }
                    single<ErrorReporter> { reporter }
                    single<FeatureFlagReader> { flags }
                    single<CoroutineScope>(named(CONFIG_STORE_SCOPE)) { storeScope }
                },
            )
        }
    return try {
        block(application.koin)
    } finally {
        application.close()
        storeScope.coroutineContext.job.cancelAndJoin()
    }
}

/** An answer with the 24 flags. Every value is valid, and differs from its default and from the others of its type. */
internal val EVERY_FLAG: Map<String, Any> =
    mapOf(
        "telemetry_error_sample_rate" to 0.5,
        "telemetry_max_message_chars" to 101,
        "telemetry_max_errors_per_process" to 102,
        "min_supported_app_version" to "5.1.0",
        "privacy_policy_url" to "https://example.org/privacy",
        "vndb_token_page_url" to "https://beta.vndb.org/tokens",
        "genres" to listOf("Zeta", "Alpha", "Slice of Life"),
        "vndb_list_fresh_seconds" to 103,
        "vndb_list_full_read_seconds" to 3_604,
        "vndb_details_fresh_seconds" to 3_605,
        "vndb_releases_fresh_seconds" to 3_606,
        "vndb_bucket_capacity" to 5,
        "vndb_bucket_refill_ms" to 106,
        "vndb_max_retries" to 2,
        "vndb_backoff_seconds" to listOf(4.5, 1.0),
        "vndb_max_retry_after_seconds" to 107,
        "vndb_max_pages" to 108,
        "vndb_max_results_per_page" to 109,
        "vndb_max_filter_predicates" to 110,
        "vndb_max_ids_in_or" to 111,
        "vndb_connect_timeout_seconds" to 1.5,
        "vndb_socket_timeout_seconds" to 2.5,
        "vndb_call_timeout_seconds" to 3.5,
        "vndb_max_error_body_chars" to 112,
    )
