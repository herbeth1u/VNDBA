package org.vndba.domain.session

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.confirmVerified
import io.mockk.just
import io.mockk.mockkClass
import io.mockk.runs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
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
import org.vndba.data.release.ReleaseRepository
import org.vndba.data.session.SessionRepository
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.data.vnlist.VnListRepository

/** `L4-I14` and `L5-I23`. The Repositories are mocks (TEST-12): a call that is not stubbed, such as a request, throws. */
@OptIn(ExperimentalCoroutinesApi::class)
class LogOutUseCaseTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(sessionDomainModule) }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    private lateinit var sessionRepository: SessionRepository
    private lateinit var vnListRepository: VnListRepository
    private lateinit var vnDetailsRepository: VnDetailsRepository
    private lateinit var characterRepository: CharacterRepository
    private lateinit var releaseRepository: ReleaseRepository

    @Before
    fun setUp() {
        sessionRepository =
            declareMock {
                coEvery { clearSession() } just runs
                coEvery { withoutOperations(any<suspend () -> Unit>()) } coAnswers { firstArg<suspend () -> Unit>()() }
            }
        vnListRepository = declareMock { coEvery { clearList() } just runs }
        vnDetailsRepository = declareMock { coEvery { clearDetailsCache() } just runs }
        characterRepository = declareMock { coEvery { clearCharacterCache() } just runs }
        releaseRepository = declareMock { coEvery { clearReleaseCache() } just runs }
    }

    @Test
    fun theStepsRunInOrder() =
        runTest(UnconfinedTestDispatcher()) {
            get<LogOutUseCase>()()

            verifyEveryStep()
            confirmNothingElseWasCalled()
        }

    @Test
    fun theStepsRunInsideTheGuard() =
        runTest(UnconfinedTestDispatcher()) {
            val logOut = get<LogOutUseCase>()
            coEvery { sessionRepository.withoutOperations(any<suspend () -> Unit>()) } returns Unit

            logOut()

            // The guard did not call its block, and nothing else was called.
            confirmNothingElseWasCalled()

            coEvery { sessionRepository.withoutOperations(any<suspend () -> Unit>()) } coAnswers { firstArg<suspend () -> Unit>()() }

            logOut()

            verifyEveryStep()
            confirmNothingElseWasCalled()
        }

    @Test
    fun aFailureStopsTheLaterSteps() =
        runTest(UnconfinedTestDispatcher()) {
            val failure = IllegalStateException("test")
            val logOut = get<LogOutUseCase>()

            coEvery { vnDetailsRepository.clearDetailsCache() } throws failure
            assertPropagated(failure, runCatching { logOut() }.exceptionOrNull())
            coVerify(exactly = 1) { vnListRepository.clearList() }
            coVerify(exactly = 1) { vnDetailsRepository.clearDetailsCache() }
            coVerify(exactly = 1) { characterRepository.clearCharacterCache() }
            coVerify(exactly = 1) { releaseRepository.clearReleaseCache() }
            confirmNothingElseWasCalled()

            coEvery { vnListRepository.clearList() } throws failure
            assertPropagated(failure, runCatching { logOut() }.exceptionOrNull())
            coVerify(exactly = 2) { vnListRepository.clearList() }
            coVerify(exactly = 1) { vnDetailsRepository.clearDetailsCache() }
            coVerify(exactly = 1) { characterRepository.clearCharacterCache() }
            coVerify(exactly = 1) { releaseRepository.clearReleaseCache() }
            confirmNothingElseWasCalled()
        }

    @Test
    fun aFailureOfACacheDoesNotKeepTheOthers() =
        runTest(UnconfinedTestDispatcher()) {
            val failures = List(3) { IllegalStateException("cache $it") }
            val logOut = get<LogOutUseCase>()

            coEvery { releaseRepository.clearReleaseCache() } throws failures[2]
            assertPropagated(failures[2], runCatching { logOut() }.exceptionOrNull())
            coEvery { characterRepository.clearCharacterCache() } throws failures[1]
            assertPropagated(failures[1], runCatching { logOut() }.exceptionOrNull())
            coEvery { vnDetailsRepository.clearDetailsCache() } throws failures[0]
            assertPropagated(failures[0], runCatching { logOut() }.exceptionOrNull())

            coVerify(exactly = 3) { vnDetailsRepository.clearDetailsCache() }
            coVerify(exactly = 3) { characterRepository.clearCharacterCache() }
            coVerify(exactly = 3) { releaseRepository.clearReleaseCache() }
            coVerify(exactly = 0) { sessionRepository.clearSession() }
        }

    @Test
    fun theStepsFinishWhenTheCallerIsCancelled() =
        runTest(UnconfinedTestDispatcher()) {
            val latch = CompletableDeferred<Unit>()
            coEvery { vnListRepository.clearList() } coAnswers { latch.await() }
            val logOut = get<LogOutUseCase>()

            val caller = launch { logOut() }
            coVerify(exactly = 1) { vnListRepository.clearList() }
            coVerify(exactly = 0) { vnDetailsRepository.clearDetailsCache() }
            coVerify(exactly = 0) { characterRepository.clearCharacterCache() }
            coVerify(exactly = 0) { releaseRepository.clearReleaseCache() }
            caller.cancel()
            latch.complete(Unit)
            caller.join()

            assertTrue("the caller was cancelled", caller.isCancelled)
            verifyEveryStep()
        }

    /**
     * Not `assertSame`: when assertions are on, as in a test, `withContext` rethrows a copy of the exception whose cause
     * is the original (stack trace recovery of the coroutines library).
     */
    private fun assertPropagated(
        expected: Throwable,
        actual: Throwable?,
    ) = assertTrue("expected $expected, got $actual", actual === expected || actual?.cause === expected)

    private fun verifyEveryStep() =
        coVerifyOrder {
            vnListRepository.clearList()
            vnDetailsRepository.clearDetailsCache()
            characterRepository.clearCharacterCache()
            releaseRepository.clearReleaseCache()
            sessionRepository.clearSession()
        }

    private fun confirmNothingElseWasCalled() {
        coVerify { sessionRepository.withoutOperations(any<suspend () -> Unit>()) }
        confirmVerified(sessionRepository, vnListRepository, vnDetailsRepository, characterRepository, releaseRepository)
    }
}
