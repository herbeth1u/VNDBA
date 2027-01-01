package org.vndba.domain.session

import io.mockk.clearMocks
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.get
import org.koin.test.mock.MockProviderRule
import org.koin.test.mock.declareMock
import org.vndba.core.network.NetworkException
import org.vndba.data.character.CharacterRepository
import org.vndba.data.release.ReleaseRepository
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.data.vnlist.VnListRepository
import java.io.IOException

/** `L4-I12`, `L4-I13` and `L5-I23`. The Repositories are mocks (TEST-12), so nothing that `:app` provides is resolved. */
@OptIn(ExperimentalCoroutinesApi::class)
class LogInUseCaseTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(sessionDomainModule) }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    private val account = Account("u1", "alice", Permissions(listRead = true, listWrite = false))

    private lateinit var sessionRepository: SessionRepository
    private lateinit var vnListRepository: VnListRepository
    private lateinit var vnDetailsRepository: VnDetailsRepository
    private lateinit var characterRepository: CharacterRepository
    private lateinit var releaseRepository: ReleaseRepository

    @Before
    fun setUp() {
        sessionRepository =
            declareMock {
                coEvery { fetchAccount(any()) } returns account
                coEvery { listOwnerId() } returns null
                coEvery { saveSession(any(), any()) } just runs
                coEvery { withoutOperations(any<suspend () -> Unit>()) } coAnswers { firstArg<suspend () -> Unit>()() }
            }
        vnListRepository = declareMock { coEvery { clearList() } just runs }
        vnDetailsRepository = declareMock { coEvery { clearDetailsCache() } just runs }
        characterRepository = declareMock { coEvery { clearCharacterCache() } just runs }
        releaseRepository = declareMock { coEvery { clearReleaseCache() } just runs }
    }

    @Test
    fun sameAccountKeepsTheCaches() =
        runTest(UnconfinedTestDispatcher()) {
            coEvery { sessionRepository.listOwnerId() } returns "u1"

            val loggedIn = get<LogInUseCase>()("abc")

            assertEquals(account, loggedIn)
            coVerifyOrder {
                sessionRepository.fetchAccount("abc")
                sessionRepository.listOwnerId()
                sessionRepository.saveSession("abc", account)
            }
            confirmNothingElseWasCalled()
        }

    @Test
    fun anotherAccountOrNoOwnerClearsEveryCacheBeforeSaving() =
        runTest(UnconfinedTestDispatcher()) {
            for (owner in listOf("u9", null)) {
                forgetTheCalls()
                coEvery { sessionRepository.listOwnerId() } returns owner

                get<LogInUseCase>()("abc")

                coVerifyOrder {
                    sessionRepository.fetchAccount("abc")
                    sessionRepository.listOwnerId()
                    sessionRepository.withoutOperations(any<suspend () -> Unit>())
                    vnListRepository.clearList()
                    vnDetailsRepository.clearDetailsCache()
                    characterRepository.clearCharacterCache()
                    releaseRepository.clearReleaseCache()
                    sessionRepository.saveSession("abc", account)
                }
                confirmNothingElseWasCalled()
            }
        }

    @Test
    fun anotherAccountIsStoredInsideTheGuard() =
        runTest(UnconfinedTestDispatcher()) {
            val logIn = get<LogInUseCase>()
            for (owner in listOf("u9", null)) {
                forgetTheCalls()
                coEvery { sessionRepository.listOwnerId() } returns owner
                coEvery { sessionRepository.withoutOperations(any<suspend () -> Unit>()) } returns Unit

                logIn("abc")

                // The guard did not call its block: neither the clears nor the save are outside it.
                coVerify(exactly = 0) { vnListRepository.clearList() }
                coVerify(exactly = 0) { vnDetailsRepository.clearDetailsCache() }
                coVerify(exactly = 0) { characterRepository.clearCharacterCache() }
                coVerify(exactly = 0) { releaseRepository.clearReleaseCache() }
                coVerify(exactly = 0) { sessionRepository.saveSession(any(), any()) }

                coEvery { sessionRepository.withoutOperations(any<suspend () -> Unit>()) } coAnswers { firstArg<suspend () -> Unit>()() }

                logIn("abc")

                coVerify(exactly = 1) { vnListRepository.clearList() }
                coVerify(exactly = 1) { vnDetailsRepository.clearDetailsCache() }
                coVerify(exactly = 1) { characterRepository.clearCharacterCache() }
                coVerify(exactly = 1) { releaseRepository.clearReleaseCache() }
                coVerify(exactly = 1) { sessionRepository.saveSession("abc", account) }
            }

            forgetTheCalls()
            coEvery { sessionRepository.listOwnerId() } returns "u1"

            logIn("abc")

            coVerify(exactly = 0) { sessionRepository.withoutOperations(any<suspend () -> Unit>()) }
            coVerify(exactly = 1) { sessionRepository.saveSession("abc", account) }
        }

    @Test
    fun aFailedVerificationWritesNothing() =
        runTest(UnconfinedTestDispatcher()) {
            val failures =
                listOf(
                    NetworkException.Unauthorized("GET /authinfo"),
                    NetworkException.Offline("GET /authinfo", IOException("test")),
                    NetworkException.RateLimited("GET /authinfo", retryAfter = null),
                )
            for (failure in failures) {
                forgetTheCalls()
                coEvery { sessionRepository.fetchAccount(any()) } throws failure

                val thrown = runCatching { get<LogInUseCase>()("abc") }.exceptionOrNull()

                assertSame(failure, thrown)
                coVerify(exactly = 1) { sessionRepository.fetchAccount("abc") }
                confirmNothingElseWasCalled()
            }
        }

    @Test
    fun theStepsAfterTheVerificationFinishWhenTheCallerIsCancelled() =
        runTest(UnconfinedTestDispatcher()) {
            val latch = CompletableDeferred<Unit>()
            coEvery { vnListRepository.clearList() } coAnswers { latch.await() }
            val logIn = get<LogInUseCase>()

            val caller = launch { logIn("abc") }
            coVerify(exactly = 1) { vnListRepository.clearList() }
            coVerify(exactly = 0) { vnDetailsRepository.clearDetailsCache() }
            coVerify(exactly = 0) { characterRepository.clearCharacterCache() }
            coVerify(exactly = 0) { releaseRepository.clearReleaseCache() }
            caller.cancel()
            latch.complete(Unit)
            caller.join()

            assertTrue("the caller was cancelled", caller.isCancelled)
            coVerifyOrder {
                vnListRepository.clearList()
                vnDetailsRepository.clearDetailsCache()
                characterRepository.clearCharacterCache()
                releaseRepository.clearReleaseCache()
                sessionRepository.saveSession("abc", account)
            }
        }

    @Test
    fun theTokenIsTrimmedAndABlankOneIsRefused() =
        runTest(UnconfinedTestDispatcher()) {
            val logIn = get<LogInUseCase>()

            for ((typed, sent) in listOf("  abc\n" to "abc", "ABC_1" to "ABC_1")) {
                logIn(typed)

                coVerify(exactly = 1) { sessionRepository.fetchAccount(sent) }
                coVerify(exactly = 1) { sessionRepository.saveSession(sent, account) }
            }

            forgetTheCalls()
            for (blank in listOf("", " \n")) {
                val thrown = runCatching { logIn(blank) }.exceptionOrNull()

                assertTrue("a blank text is refused, got $thrown", thrown is IllegalArgumentException)
            }
            confirmNothingElseWasCalled()
        }

    private fun forgetTheCalls() = clearMocks(sessionRepository, vnListRepository, vnDetailsRepository, characterRepository, releaseRepository, answers = false)

    private fun confirmNothingElseWasCalled() = confirmVerified(sessionRepository, vnListRepository, vnDetailsRepository, characterRepository, releaseRepository)
}
