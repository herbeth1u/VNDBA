package org.vndba.domain.vndetails

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockkClass
import io.mockk.runs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.get
import org.koin.test.mock.MockProviderRule
import org.koin.test.mock.declareMock
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.data.vndetails.model.VnNotFoundException
import org.vndba.support.vndbmodel.VnId

/** `L8-I1`. The two Repositories are mocks (TEST-12), so nothing that `:app` provides is resolved. */
@OptIn(ExperimentalCoroutinesApi::class)
class RefreshVnDetailsUseCaseTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(vnDetailsDomainModule) }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    private val v17 = VnId(17)
    private val remoteConfig = MutableStateFlow(RemoteConfig.Default)
    private lateinit var vnDetailsRepository: VnDetailsRepository

    @Before
    fun setUp() {
        declareMock<RemoteConfigRepository> { every { config } returns remoteConfig }
        vnDetailsRepository = declareMock { coEvery { refreshDetails(any(), any()) } just runs }
    }

    @Test
    fun theAgeComesFromTheConfiguration() =
        runTest(UnconfinedTestDispatcher()) {
            val refresh = get<RefreshVnDetailsUseCase>()

            refresh(v17, force = false)
            coVerify(exactly = 1) { vnDetailsRepository.refreshDetails(v17, 86_400) }

            remoteConfig.value = RemoteConfig.Default.copy(detailsFreshSeconds = 3_600)
            refresh(v17, force = false)
            coVerify(exactly = 1) { vnDetailsRepository.refreshDetails(v17, 3_600) }

            refresh(v17, force = true)
            coVerify(exactly = 1) { vnDetailsRepository.refreshDetails(v17, 0) }

            val failure = VnNotFoundException(v17)
            coEvery { vnDetailsRepository.refreshDetails(any(), any()) } throws failure
            assertSame(failure, runCatching { refresh(v17, force = false) }.exceptionOrNull())
        }
}
