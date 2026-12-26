package org.vndba.domain.vnlist

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockkClass
import io.mockk.runs
import io.mockk.slot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.get
import org.koin.test.mock.MockProviderRule
import org.koin.test.mock.declareMock
import org.vndba.core.network.NetworkException
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.session.SessionException
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import org.vndba.data.session.model.Session
import org.vndba.data.vnlist.VnListRepository
import org.vndba.data.vnlist.model.VnListSyncAges
import org.vndba.data.vnlist.model.VnListSyncTrigger
import java.io.IOException

/** Made up: never a token that was issued. */
private const val TEST_TOKEN = "test-token-value"

/** `L5-I14` and `L5-I18`. The three Repositories are mocks (TEST-12), so nothing that `:app` provides is resolved. */
@OptIn(ExperimentalCoroutinesApi::class)
class SyncVnListUseCaseTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(vnListDomainModule) }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    private val account = Account("u1", "alice", Permissions(listRead = true, listWrite = false))
    private val sessions = MutableStateFlow<Session>(Session.Connected(account))

    private val remoteConfig = MutableStateFlow(RemoteConfig.Default)

    private lateinit var sessionRepository: SessionRepository
    private lateinit var vnListRepository: VnListRepository

    @Before
    fun setUp() {
        declareMock<RemoteConfigRepository> { every { config } returns remoteConfig }
        sessionRepository =
            declareMock {
                every { session } returns sessions
                coEvery { withToken(any<suspend (String) -> Unit>()) } coAnswers {
                    firstArg<suspend (String) -> Unit>()(TEST_TOKEN)
                }
            }
        vnListRepository = declareMock { coEvery { sync(any(), any(), any(), any(), any(), any()) } just runs }
    }

    @Test
    fun nothingRunsWithoutAConnectedSession() =
        runTest(UnconfinedTestDispatcher()) {
            val sync = get<SyncVnListUseCase>()

            for (state in listOf(Session.NotConnected, Session.Expired(account))) {
                sessions.value = state
                sync(VnListSyncTrigger.Manual)
            }
            for (failure in listOf(SessionException.NotConnected(), SessionException.Expired())) {
                coEvery { sessionRepository.withToken(any<suspend (String) -> Unit>()) } throws failure
                sync(VnListSyncTrigger.Manual)
            }

            coVerify(exactly = 0) { vnListRepository.sync(any(), any(), any(), any(), any(), any()) }
        }

    @Test
    fun theRunGetsTheAccountAndRefreshesIt() =
        runTest(UnconfinedTestDispatcher()) {
            val sync = get<SyncVnListUseCase>()

            for (trigger in VnListSyncTrigger.entries) {
                for (listRead in listOf(true, false)) {
                    val stored = account.copy(permissions = Permissions(listRead = listRead, listWrite = true))
                    val refreshed = account.copy(permissions = Permissions(listRead = !listRead, listWrite = true))
                    sessions.value = Session.Connected(stored)
                    coEvery { sessionRepository.refreshAccount(TEST_TOKEN) } returns refreshed
                    val refresh = slot<suspend () -> Boolean>()
                    coEvery { vnListRepository.sync(any(), any(), any(), any(), any(), capture(refresh)) } just runs

                    sync(trigger)

                    coVerify(exactly = 1) { vnListRepository.sync(TEST_TOKEN, "u1", listRead, trigger, VnListSyncAges(300, 86_400), any()) }
                    assertEquals(!listRead, refresh.captured())
                }
            }
            coVerify(exactly = 4) { sessionRepository.refreshAccount(TEST_TOKEN) }
        }

    @Test
    fun theAgesComeFromTheRemoteConfiguration() =
        runTest(UnconfinedTestDispatcher()) {
            remoteConfig.value = RemoteConfig.Default.copy(listFreshSeconds = 60, listFullReadSeconds = 3_600)

            get<SyncVnListUseCase>()(VnListSyncTrigger.Automatic)

            val ages = VnListSyncAges(fresh = 60, fullRead = 3_600)
            coVerify(exactly = 1) { vnListRepository.sync(any(), any(), any(), any(), ages, any()) }
        }

    @Test
    fun onlyUnexpectedFailuresAreThrown() =
        runTest(UnconfinedTestDispatcher()) {
            val sync = get<SyncVnListUseCase>()
            val endpoint = "POST /ulist"
            val swallowed =
                listOf(
                    NetworkException.Offline(endpoint, IOException("test")),
                    NetworkException.Unauthorized(endpoint),
                    SessionException.NotConnected(),
                )
            val thrown =
                listOf(
                    IllegalStateException("test"),
                    NetworkException.Malformed(endpoint, reason = "test"),
                    CancellationException("test"),
                )

            for (failure in swallowed) {
                coEvery { vnListRepository.sync(any(), any(), any(), any(), any(), any()) } throws failure
                assertNull("$failure", runCatching { sync(VnListSyncTrigger.Automatic) }.exceptionOrNull())
            }
            for (failure in thrown) {
                coEvery { vnListRepository.sync(any(), any(), any(), any(), any(), any()) } throws failure
                assertSame(failure, runCatching { sync(VnListSyncTrigger.Automatic) }.exceptionOrNull())
            }
        }
}
