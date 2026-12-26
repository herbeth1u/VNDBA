package org.vndba.data.session.remote

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.FeatureFlagReader
import org.vndba.core.testing.FakeAppInfo
import org.vndba.core.testing.FakeFeatureFlagReader
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.config.model.VndbClientConfig
import org.vndba.data.session.newTemporaryDirectory
import org.vndba.data.session.sessionDataModule
import org.vndba.support.vndbclient.VndbClientSettings
import org.vndba.support.vndbclient.VndbClientSettingsProvider
import java.io.File
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** `LT-I8`: the remote values that the VNDB client gets. `:data:config` does not see the client, so the test is here. */
class VndbClientSettingsMapperTest {
    private val parent = newTemporaryDirectory()

    @After
    fun cleanUp() {
        parent.deleteRecursively()
    }

    @Test
    fun theDefaultsAreThoseOfTheClient() {
        assertEquals(VndbClientSettings(), RemoteConfig.Default.vndbClient.toSettings())
    }

    @Test
    fun eachValueReachesItsMember() {
        val config =
            VndbClientConfig(
                bucketCapacity = 1,
                bucketRefillMs = 2_500,
                maxRetries = 2,
                backoffSeconds = listOf(0.5, 60.0),
                maxRetryAfterSeconds = 120,
                maxPages = 3,
                maxResultsPerPage = 4,
                maxFilterPredicates = 5,
                maxIdsInOr = 6,
                connectTimeoutSeconds = 0.001,
                socketTimeoutSeconds = 7.0,
                callTimeoutSeconds = 0.0,
                maxErrorBodyChars = 8,
            )

        assertEquals(
            VndbClientSettings(
                bucketCapacity = 1,
                bucketRefillInterval = 2.5.seconds,
                maxRetries = 2,
                backoff = listOf(500.milliseconds, 1.minutes),
                maxRetryAfter = 2.minutes,
                maxPages = 3,
                maxResultsPerPage = 4,
                maxFilterPredicates = 5,
                maxIdsInOr = 6,
                connectTimeout = 1.milliseconds,
                socketTimeout = 7.seconds,
                callTimeout = 0.seconds,
                maxErrorBodyChars = 8,
            ),
            config.toSettings(),
        )
    }

    @Test
    fun theProviderReadsTheStoredConfiguration() =
        runTest {
            val directory = File(parent, "datastore")
            withKoin(directory) { koin ->
                val provider = koin.get<VndbClientSettingsProvider>()
                assertFalse("creating the provider reads no file", directory.exists())

                koin.get<RemoteConfigRepository>().refresh()

                assertEquals(1, provider.settings().bucketCapacity)
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun TestScope.withKoin(
        directory: File,
        block: suspend (Koin) -> Unit,
    ) {
        val edges =
            module {
                single<AppInfo> { FakeAppInfo(dataStoreDirectory = directory) }
                single<AppDispatchers> { TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)) }
                single<ErrorReporter> { RecordingErrorReporter() }
                single<FeatureFlagReader> { FakeFeatureFlagReader(mapOf("vndb_bucket_capacity" to 1)) }
            }
        val application = koinApplication { modules(sessionDataModule, edges) }
        try {
            block(application.koin)
        } finally {
            application.close()
        }
    }
}
