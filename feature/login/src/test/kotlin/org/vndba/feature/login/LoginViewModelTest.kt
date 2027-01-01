package org.vndba.feature.login

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockkClass
import io.mockk.runs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.get
import org.koin.test.mock.MockProviderRule
import org.koin.test.mock.declareMock
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.network.NetworkException
import org.vndba.core.testing.BreakableSource
import org.vndba.core.testing.MainDispatcherRule
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import org.vndba.data.session.model.Session
import org.vndba.domain.session.LogInUseCase
import org.vndba.domain.session.LogOutUseCase
import java.io.IOException
import java.security.GeneralSecurityException

/** Made up, in the shape of a VNDB token: never a token that was issued. */
private const val TEST_TOKEN = "tttt-sssss-rrrrr-qqqq-ppppp-ooooo-nnnn"

private val ACCOUNT = Account("u1", "alice", Permissions(listRead = true, listWrite = true))

/** TEST-3 and TEST-12: the two Repositories and the two use cases are mocks, everything else is a fake. */
@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest : KoinTest {
    private val errorReporter = RecordingErrorReporter()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(
                loginFeatureModule,
                module {
                    single<ErrorReporter> { errorReporter }
                    // Created on the first use, so after `MainDispatcherRule` has started.
                    single<AppDispatchers> { TestAppDispatchers() }
                },
            )
        }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    /** Null until the store gives its first value. */
    private val session = MutableStateFlow<Session?>(null)
    private val sessionStore = BreakableSource()
    private val configStore = BreakableSource(IllegalStateException("config"))
    private val remoteConfig = MutableStateFlow<RemoteConfig?>(RemoteConfig.Default)

    private lateinit var logIn: LogInUseCase
    private lateinit var logOut: LogOutUseCase

    @Before
    fun setUp() {
        val sessions = sessionStore.flowOf(session.filterNotNull())
        declareMock<SessionRepository> { every { session } returns sessions }
        declareMock<RemoteConfigRepository> { every { config } returns configStore.flowOf(remoteConfig.filterNotNull()) }
        logIn = declareMock { coEvery { this@declareMock.invoke(any()) } returns ACCOUNT }
        logOut = declareMock { coEvery { this@declareMock.invoke() } just runs }
    }

    /** The ViewModel of Koin, with its state collected as the Route does it. */
    private fun TestScope.collectedViewModel(): LoginViewModel {
        val viewModel = get<LoginViewModel>()
        backgroundScope.launch { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun theStateFollowsTheSession() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()
            assertEquals(LOADING, viewModel.uiState.value)

            session.value = Session.NotConnected
            assertEquals(LOADING.copy(status = LoginStatus.NotConnected), viewModel.uiState.value)

            val readOnly = ACCOUNT.copy(permissions = Permissions(listRead = true, listWrite = false))
            val connected =
                LOADING.copy(
                    status = LoginStatus.Connected,
                    username = "alice",
                    userId = "u1",
                    canReadList = true,
                    canEditList = false,
                )
            session.value = Session.Connected(readOnly)
            assertEquals(connected, viewModel.uiState.value)

            session.value = Session.Expired(readOnly)
            assertEquals(connected.copy(status = LoginStatus.Expired), viewModel.uiState.value)

            val writeOnly = ACCOUNT.copy(permissions = Permissions(listRead = false, listWrite = true))
            session.value = Session.Connected(writeOnly)
            assertEquals(connected.copy(canReadList = false, canEditList = true), viewModel.uiState.value)
        }

    /** `ARCH-STATE-25`. */
    @Test
    fun anUnreadableSessionIsAnErrorThenABanner() =
        runTest(UnconfinedTestDispatcher()) {
            session.value = Session.Connected(ACCOUNT)
            sessionStore.breakDown()
            val viewModel = collectedViewModel()
            assertEquals(LOADING.copy(status = LoginStatus.Unreadable, hasReadFailed = true), viewModel.uiState.value)

            sessionStore.repair()
            viewModel.onRetry()
            val connected = viewModel.uiState.value
            assertEquals(LoginStatus.Connected, connected.status)
            assertFalse(connected.hasReadFailed)

            sessionStore.breakDown()
            assertEquals(connected.copy(hasReadFailed = true), viewModel.uiState.value)
            sessionStore.repair()
            viewModel.onRetry()
            assertEquals(connected, viewModel.uiState.value)
            assertEquals(List(2) { "${sessionStore.failure}" }, errorReporter.captured.map { "$it" })
        }

    /** `ARCH-STATE-25`: the configuration has a default. */
    @Test
    fun anUnreadableConfigurationChangesNothing() =
        runTest(UnconfinedTestDispatcher()) {
            configStore.breakDown()
            session.value = Session.NotConnected
            val viewModel = collectedViewModel()
            assertEquals(LOADING.copy(status = LoginStatus.NotConnected), viewModel.uiState.value)
            assertEquals(listOf("${configStore.failure}"), errorReporter.captured.map { "$it" })
        }

    @Test
    fun theTokenPageFollowsTheRemoteConfiguration() =
        runTest(UnconfinedTestDispatcher()) {
            session.value = Session.NotConnected
            remoteConfig.value = null
            val viewModel = collectedViewModel()
            assertEquals("before the file is read", "https://vndb.org/u/tokens", viewModel.uiState.value.tokenPageUrl)

            remoteConfig.value = RemoteConfig.Default.copy(tokenPageUrl = "https://beta.vndb.org/tokens")

            assertEquals("https://beta.vndb.org/tokens", viewModel.uiState.value.tokenPageUrl)
        }

    @Test
    fun anyTextThatIsNotBlankCanBeSent() =
        runTest(UnconfinedTestDispatcher()) {
            session.value = Session.NotConnected
            val viewModel = collectedViewModel()

            for (blank in listOf("", "  ", "\n")) {
                viewModel.type(blank)
                assertFalse("[$blank]", viewModel.uiState.value.canLogIn)
            }
            for (text in listOf("a", "ABC", "a b", "x".repeat(200))) {
                viewModel.type(text)
                assertTrue("[$text]", viewModel.uiState.value.canLogIn)
            }

            val answer = CompletableDeferred<Account>()
            coEvery { logIn(any()) } coAnswers { answer.await() }
            viewModel.onLogIn()
            assertEquals(LoginOperation.Checking, viewModel.uiState.value.operation)
            assertFalse(viewModel.uiState.value.canLogIn)
        }

    @Test
    fun aTokenWithoutPermissionsIsAccepted() =
        runTest(UnconfinedTestDispatcher()) {
            session.value = Session.NotConnected
            val account = Account("u1", "alice", Permissions(listRead = false, listWrite = false))
            coEvery { logIn(any()) } coAnswers {
                session.value = Session.Connected(account)
                account
            }
            val viewModel = collectedViewModel()

            viewModel.type(TEST_TOKEN)
            viewModel.onLogIn()

            val state = viewModel.uiState.value
            assertEquals(LoginStatus.Connected, state.status)
            assertNull(state.failure)
            assertFalse(state.canReadList)
            assertFalse(state.canEditList)
        }

    @Test
    fun theTokenNeverLeavesTheTextFlow() =
        runTest(UnconfinedTestDispatcher()) {
            session.value = Session.NotConnected
            val viewModel = collectedViewModel()

            viewModel.type(TEST_TOKEN)
            viewModel.onToggleTokenVisible()
            assertTrue(viewModel.uiState.value.tokenVisible)
            assertFalse(TEST_TOKEN in viewModel.uiState.value.toString())

            coEvery { logIn(any()) } throws NetworkException.Unauthorized("GET /authinfo")
            viewModel.onLogIn()
            assertEquals(TEST_TOKEN, viewModel.text)
            assertTrue(viewModel.uiState.value.tokenVisible)
            assertFalse(TEST_TOKEN in viewModel.uiState.value.toString())

            coEvery { logIn(any()) } returns ACCOUNT
            viewModel.onLogIn()
            coVerify(exactly = 2) { logIn(TEST_TOKEN) }
            assertEquals("", viewModel.text)
            Snapshot.sendApplyNotifications()
            assertFalse(viewModel.uiState.value.canLogIn)
            viewModel.undo()
            assertEquals("", viewModel.text)
            assertFalse(viewModel.uiState.value.tokenVisible)
            assertNull(viewModel.uiState.value.failure)
        }

    @Test
    fun everyFailureMapsToOneState() =
        runTest(UnconfinedTestDispatcher()) {
            session.value = Session.NotConnected
            val viewModel = collectedViewModel()
            viewModel.type(TEST_TOKEN)
            val endpoint = "GET /authinfo"
            val expected =
                listOf(
                    NetworkException.Unauthorized(endpoint) to LoginFailure.Rejected,
                    NetworkException.Offline(endpoint, IOException("test")) to LoginFailure.Offline,
                    NetworkException.RateLimited(endpoint, retryAfter = null) to LoginFailure.RateLimited,
                    NetworkException.Server(endpoint, status = 502) to LoginFailure.Server,
                )
            val unexpected =
                listOf(
                    NetworkException.Malformed(endpoint, reason = "test"),
                    NetworkException.Unknown(endpoint, status = null, body = null),
                    IOException("test"),
                    GeneralSecurityException("test"),
                )

            for ((exception, failure) in expected + unexpected.map { it to LoginFailure.Unexpected }) {
                coEvery { logIn(any()) } throws exception
                viewModel.onLogIn()
                assertEquals("$exception", failure, viewModel.uiState.value.failure)
                assertEquals("$exception", LoginOperation.Idle, viewModel.uiState.value.operation)
            }
            assertEquals(unexpected, errorReporter.captured)

            coEvery { logIn(any()) } throws CancellationException("test")
            viewModel.onLogIn()
            assertNull(viewModel.uiState.value.failure)
            assertEquals(LoginOperation.Idle, viewModel.uiState.value.operation)
            assertEquals(unexpected, errorReporter.captured)
        }

    @Test
    fun oneOperationRunsAtATime() =
        runTest(UnconfinedTestDispatcher()) {
            session.value = Session.NotConnected
            val viewModel = collectedViewModel()
            val operation = { viewModel.uiState.value.operation }

            viewModel.type(" \n")
            viewModel.onLogIn()
            viewModel.onLogOutRequested()
            viewModel.onLogOutConfirmed()
            assertEquals(LoginOperation.Idle, operation())
            coVerify(exactly = 0) { logIn(any()) }
            coVerify(exactly = 0) { logOut() }

            session.value = Session.Connected(ACCOUNT)
            val answer = CompletableDeferred<Account>()
            coEvery { logIn(any()) } coAnswers { answer.await() }
            viewModel.type(TEST_TOKEN)
            viewModel.onLogIn()
            viewModel.onLogIn()
            viewModel.onLogOutRequested()
            assertEquals(TEST_TOKEN, viewModel.text)
            assertEquals(LoginOperation.Checking, operation())
            answer.complete(ACCOUNT)
            assertEquals(LoginOperation.Idle, operation())
            coVerify(exactly = 1) { logIn(any()) }

            viewModel.onLogOutConfirmed()
            coVerify(exactly = 0) { logOut() }

            val done = CompletableDeferred<Unit>()
            coEvery { logOut() } coAnswers { done.await() }
            viewModel.onLogOutRequested()
            assertEquals(LoginOperation.ConfirmingLogout, operation())
            viewModel.onLogOutDismissed()
            assertEquals(LoginOperation.Idle, operation())
            viewModel.onLogOutRequested()
            assertEquals(LoginOperation.ConfirmingLogout, operation())
            viewModel.onLogOutConfirmed()
            viewModel.onLogOutConfirmed()
            viewModel.onLogOutDismissed()
            assertEquals(LoginOperation.LoggingOut, operation())
            done.complete(Unit)
            assertEquals(LoginOperation.Idle, operation())
            coVerify(exactly = 1) { logOut() }
        }

    @Test
    fun aFailedLogoutShowsLogOutFailed() =
        runTest(UnconfinedTestDispatcher()) {
            session.value = Session.Expired(ACCOUNT)
            val failure = IllegalStateException("test")
            coEvery { logOut() } throws failure
            val viewModel = collectedViewModel()

            viewModel.onLogOutRequested()
            viewModel.onLogOutConfirmed()

            assertEquals(LoginFailure.LogOutFailed, viewModel.uiState.value.failure)
            assertEquals(LoginOperation.Idle, viewModel.uiState.value.operation)
            assertEquals(listOf<Throwable>(failure), errorReporter.captured)

            viewModel.type("a")
            assertNull(viewModel.uiState.value.failure)
        }
}

private val LoginViewModel.text: String get() = token.value.text.toString()

private fun LoginViewModel.undo() = token.value.undoState.undo()

/** What the field does with a key press. No UI runs here, so the test sends the notification that `snapshotFlow` waits for. */
private fun LoginViewModel.type(text: String) {
    token.value.setTextAndPlaceCursorAtEnd(text)
    Snapshot.sendApplyNotifications()
}

private val LOADING = LoginUiState.loading(RemoteConfig.Default.tokenPageUrl)
