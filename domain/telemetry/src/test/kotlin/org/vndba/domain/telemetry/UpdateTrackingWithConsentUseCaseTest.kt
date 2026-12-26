package org.vndba.domain.telemetry

import io.mockk.coEvery
import io.mockk.coVerifyOrder
import io.mockk.confirmVerified
import io.mockk.just
import io.mockk.mockkClass
import io.mockk.runs
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.get
import org.koin.test.mock.MockProviderRule
import org.koin.test.mock.declareMock
import org.vndba.core.logging.ErrorReporter
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.telemetry.TelemetryIdRepository

/** `LT-I9`. The Repositories are mocks (TEST-12). So is `ErrorReporter`: the order of the two calls is what counts. */
class UpdateTrackingWithConsentUseCaseTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(telemetryDomainModule) }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    private lateinit var errorReporter: ErrorReporter
    private lateinit var remoteConfigRepository: RemoteConfigRepository
    private lateinit var telemetryIdRepository: TelemetryIdRepository

    @Before
    fun setUp() {
        errorReporter = declareMock { coEvery { reload() } just runs }
        remoteConfigRepository = declareMock { coEvery { refresh() } just runs }
        telemetryIdRepository = declareMock()
    }

    @Test
    fun theConsentIsDispatched() =
        runTest {
            val updateTracking = get<UpdateTrackingWithConsentUseCase>()

            updateTracking(enabled = false)
            coVerifyOrder { errorReporter.reload() }
            confirmVerified(errorReporter, remoteConfigRepository, telemetryIdRepository)

            updateTracking(enabled = true)
            coVerifyOrder {
                errorReporter.reload()
                errorReporter.reload()
                remoteConfigRepository.refresh()
            }
            confirmVerified(errorReporter, remoteConfigRepository, telemetryIdRepository)
        }
}
