package org.vndba.feature.settings

import io.mockk.every
import io.mockk.mockkClass
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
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
import org.vndba.core.testing.BreakableSource
import org.vndba.core.testing.MainDispatcherRule
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import org.vndba.data.session.model.Session

/** TEST-3 and TEST-12: the Repository is a mock, everything else is a fake. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest : KoinTest {
    private val errorReporter = RecordingErrorReporter()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(
                settingsFeatureModule,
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

    /** What the test expects to be reported. */
    private val expectedReports = mutableListOf<Throwable>()

    @Before
    fun setUp() {
        val sessions = sessionStore.flowOf(session.filterNotNull())
        declareMock<SessionRepository> { every { session } returns sessions }
    }

    @After
    fun tearDown() {
        assertEquals("what is reported", expectedReports.map { "$it" }, errorReporter.captured.map { "$it" })
    }

    private fun TestScope.collectedViewModel(): SettingsViewModel {
        val viewModel = get<SettingsViewModel>()
        backgroundScope.launch { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun theStateStartsAsLoading() =
        runTest(UnconfinedTestDispatcher()) {
            assertEquals(SettingsUiState(AccountRowStatus.Loading, ""), collectedViewModel().uiState.value)
        }

    @Test
    fun theAccountRowFollowsTheSession() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()

            val rows =
                listOf(
                    Session.NotConnected to SettingsUiState(AccountRowStatus.NotConnected, ""),
                    Session.Connected(account(listRead = true, listWrite = true)) to SettingsUiState(AccountRowStatus.Connected, "alice"),
                    Session.Connected(account(listRead = true, listWrite = false)) to SettingsUiState(AccountRowStatus.LimitedAccess, "alice"),
                    Session.Connected(account(listRead = false, listWrite = true)) to SettingsUiState(AccountRowStatus.LimitedAccess, "alice"),
                    Session.Connected(account(listRead = false, listWrite = false)) to SettingsUiState(AccountRowStatus.LimitedAccess, "alice"),
                    Session.Expired(account(listRead = true, listWrite = true)) to SettingsUiState(AccountRowStatus.Expired, "alice"),
                )
            for ((value, expected) in rows) {
                session.value = value
                assertEquals("$value", expected, viewModel.uiState.value)
            }
        }

    /** `ARCH-STATE-25`. */
    @Test
    fun anUnreadableSessionShowsABannerAndKeepsTheAccount() =
        runTest(UnconfinedTestDispatcher()) {
            session.value = Session.Connected(account(listRead = true, listWrite = true))
            sessionStore.breakDown()
            val viewModel = collectedViewModel()
            expectedReports += sessionStore.failure
            assertEquals(SettingsUiState(AccountRowStatus.Unreadable, "", hasReadFailed = true), viewModel.uiState.value)

            sessionStore.repair()
            viewModel.onRetry()
            assertEquals(SettingsUiState(AccountRowStatus.Connected, "alice"), viewModel.uiState.value)

            sessionStore.breakDown()
            expectedReports += sessionStore.failure
            assertEquals(SettingsUiState(AccountRowStatus.Connected, "alice", hasReadFailed = true), viewModel.uiState.value)
        }

    private fun account(
        listRead: Boolean,
        listWrite: Boolean,
    ) = Account("u1", "alice", Permissions(listRead, listWrite))
}
