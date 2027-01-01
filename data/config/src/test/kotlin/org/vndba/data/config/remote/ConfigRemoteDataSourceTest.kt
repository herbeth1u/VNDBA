package org.vndba.data.config.remote

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.core.logging.FeatureFlagReader
import org.vndba.core.testing.FakeFeatureFlagReader
import org.vndba.data.config.EVERY_FLAG
import org.vndba.data.config.configDataModule
import org.vndba.data.config.model.ConfigValues

class ConfigRemoteDataSourceTest : KoinTest {
    private val flags = FakeFeatureFlagReader()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(configDataModule, module { single<FeatureFlagReader> { flags } })
        }

    private val dataSource: ConfigRemoteDataSource by inject()

    @Test
    fun eachFlagIsReadWithItsKeyAndItsType() =
        runTest {
            assertEquals(24, EVERY_FLAG.size)
            flags.answer = EVERY_FLAG

            assertEquals(
                ConfigValues(
                    errorSampleRate = 0.5,
                    maxMessageChars = 101,
                    maxErrorsPerProcess = 102,
                    minSupportedAppVersion = "5.1.0",
                    privacyPolicyUrl = "https://example.org/privacy",
                    tokenPageUrl = "https://beta.vndb.org/tokens",
                    genres = listOf("Zeta", "Alpha", "Slice of Life"),
                    listFreshSeconds = 103,
                    listFullReadSeconds = 3_604,
                    detailsFreshSeconds = 3_605,
                    releasesFreshSeconds = 3_606,
                    bucketCapacity = 5,
                    bucketRefillMs = 106,
                    maxRetries = 2,
                    backoffSeconds = listOf(4.5, 1.0),
                    maxRetryAfterSeconds = 107,
                    maxPages = 108,
                    maxResultsPerPage = 109,
                    maxFilterPredicates = 110,
                    maxIdsInOr = 111,
                    connectTimeoutSeconds = 1.5,
                    socketTimeoutSeconds = 2.5,
                    callTimeoutSeconds = 3.5,
                    maxErrorBodyChars = 112,
                ),
                dataSource.fetch(),
            )

            flags.answer = null
            assertNull(dataSource.fetch())
        }
}
