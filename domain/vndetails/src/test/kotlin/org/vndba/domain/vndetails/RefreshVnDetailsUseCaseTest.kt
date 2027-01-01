package org.vndba.domain.vndetails

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.confirmVerified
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
import org.vndba.data.character.CharacterRepository
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.release.ReleaseRepository
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.data.vndetails.model.VnNotFoundException
import org.vndba.support.vndbmodel.VnId

/** `L8-I1`. The Repositories are mocks (TEST-12), so nothing that `:app` provides is resolved. */
@OptIn(ExperimentalCoroutinesApi::class)
class RefreshVnDetailsUseCaseTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(vnDetailsDomainModule) }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    private val v17 = VnId(17)
    private val remoteConfig = MutableStateFlow(RemoteConfig.Default)
    private lateinit var vnDetailsRepository: VnDetailsRepository
    private lateinit var characterRepository: CharacterRepository
    private lateinit var releaseRepository: ReleaseRepository

    @Before
    fun setUp() {
        declareMock<RemoteConfigRepository> { every { config } returns remoteConfig }
        vnDetailsRepository = declareMock { coEvery { refreshDetails(any(), any()) } just runs }
        characterRepository = declareMock { coEvery { refreshCharacters(any(), any()) } just runs }
        releaseRepository = declareMock { coEvery { refreshReleases(any(), any()) } just runs }
    }

    /** [part] is asked once, with this age, and nothing else is. */
    private suspend fun assertAsked(
        part: VnDetailsPart,
        force: Boolean,
        age: Long,
    ) {
        get<RefreshVnDetailsUseCase>()(v17, part, force)

        when (part) {
            VnDetailsPart.Details -> coVerify(exactly = 1) { vnDetailsRepository.refreshDetails(v17, age) }
            VnDetailsPart.Characters -> coVerify(exactly = 1) { characterRepository.refreshCharacters(v17, age) }
            VnDetailsPart.Releases -> coVerify(exactly = 1) { releaseRepository.refreshReleases(v17, age) }
        }
        confirmVerified(vnDetailsRepository, characterRepository, releaseRepository)
    }

    @Test
    fun eachPartHasItsAge() =
        runTest(UnconfinedTestDispatcher()) {
            assertAsked(VnDetailsPart.Details, force = false, age = 86_400)
            assertAsked(VnDetailsPart.Characters, force = false, age = 86_400)
            assertAsked(VnDetailsPart.Releases, force = false, age = 259_200)

            remoteConfig.value = RemoteConfig.Default.copy(detailsFreshSeconds = 3_600, releasesFreshSeconds = 7_200)
            assertAsked(VnDetailsPart.Details, force = false, age = 3_600)
            assertAsked(VnDetailsPart.Characters, force = false, age = 3_600)
            assertAsked(VnDetailsPart.Releases, force = false, age = 7_200)

            for (part in VnDetailsPart.entries) assertAsked(part, force = true, age = 0)
        }

    @Test
    fun aFailureIsThrownUnchanged() =
        runTest(UnconfinedTestDispatcher()) {
            val failure = VnNotFoundException(v17)
            coEvery { vnDetailsRepository.refreshDetails(any(), any()) } throws failure

            val thrown = runCatching { get<RefreshVnDetailsUseCase>()(v17, VnDetailsPart.Details, force = false) }.exceptionOrNull()

            assertSame(failure, thrown)
        }
}
