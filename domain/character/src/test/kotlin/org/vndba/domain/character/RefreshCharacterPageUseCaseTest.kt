package org.vndba.domain.character

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockkClass
import io.mockk.runs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.support.vndbmodel.CharacterId

/** The Repositories are mocks (TEST-12), so nothing that `:app` provides is resolved. */
@OptIn(ExperimentalCoroutinesApi::class)
class RefreshCharacterPageUseCaseTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(characterDomainModule) }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    private val c17 = CharacterId(17)
    private val remoteConfig = MutableStateFlow(RemoteConfig.Default)
    private lateinit var characterRepository: CharacterRepository
    private lateinit var vnDetailsRepository: VnDetailsRepository

    @Before
    fun setUp() {
        declareMock<RemoteConfigRepository> { every { config } returns remoteConfig }
        characterRepository = declareMock { coEvery { refreshCharacter(any(), any()) } just runs }
        vnDetailsRepository = declareMock { coEvery { refreshVnsOfCharacter(any(), any()) } just runs }
    }

    @Test
    fun thePageHasItsAge() =
        runTest(UnconfinedTestDispatcher()) {
            val refresh = get<RefreshCharacterPageUseCase>()

            suspend fun assertAge(
                force: Boolean,
                age: Long,
            ) {
                refresh(c17, force)
                coVerify(exactly = 1) { characterRepository.refreshCharacter(c17, age) }
                coVerify(exactly = 1) { vnDetailsRepository.refreshVnsOfCharacter(c17, age) }
            }

            assertAge(force = false, age = 86_400)
            remoteConfig.value = RemoteConfig.Default.copy(detailsFreshSeconds = 3_600, releasesFreshSeconds = 7_200)
            assertAge(force = false, age = 3_600)
            assertAge(force = true, age = 0)
        }

    @Test
    fun theTwoRequestsRunTogether() =
        runTest(UnconfinedTestDispatcher()) {
            val ofEntity = IllegalStateException("the entity")
            val ofVns = IllegalArgumentException("the visual novels")
            // The failures of the entity and of the visual novels, then the one that is thrown.
            val cases =
                listOf(
                    Triple(null, null, null),
                    Triple(ofEntity, null, ofEntity),
                    Triple(null, ofVns, ofVns),
                    Triple(ofEntity, ofVns, ofEntity),
                )
            for ((entityFailure, vnsFailure, expected) in cases) {
                for (entityEndsFirst in listOf(true, false)) {
                    val entity = CompletableDeferred<Unit>()
                    val vns = CompletableDeferred<Unit>()
                    var started = 0
                    coEvery { characterRepository.refreshCharacter(any(), any()) } coAnswers {
                        started++
                        entity.await()
                    }
                    coEvery { vnDetailsRepository.refreshVnsOfCharacter(any(), any()) } coAnswers {
                        started++
                        vns.await()
                    }

                    val result = async { runCatching { get<RefreshCharacterPageUseCase>()(c17, force = false) } }
                    assertEquals("both have started", 2, started)
                    val ends = listOf(entity to entityFailure, vns to vnsFailure).let { if (entityEndsFirst) it else it.reversed() }
                    val name = "$entityFailure, $vnsFailure, entity first: $entityEndsFirst"
                    for ((request, failure) in ends) {
                        assertFalse("$name: it waits for both", result.isCompleted)
                        if (failure == null) request.complete(Unit) else request.completeExceptionally(failure)
                    }

                    val thrown = result.await().exceptionOrNull()
                    assertEquals(name, expected?.javaClass, thrown?.javaClass)
                    assertEquals(name, expected?.message, thrown?.message)
                }
            }
        }

    @Test
    fun aCancellationStopsBoth() =
        runTest(UnconfinedTestDispatcher()) {
            var cancelled = 0

            suspend fun untilCancelled() {
                try {
                    awaitCancellation()
                } finally {
                    cancelled++
                }
            }
            coEvery { characterRepository.refreshCharacter(any(), any()) } coAnswers { untilCancelled() }
            coEvery { vnDetailsRepository.refreshVnsOfCharacter(any(), any()) } coAnswers { untilCancelled() }

            val job = launch { get<RefreshCharacterPageUseCase>()(c17, force = false) }
            job.cancel()
            job.join()

            assertEquals(2, cancelled)
            assertTrue(job.isCancelled)
        }
}
