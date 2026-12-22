package org.vndba.feature.settings

import io.mockk.every
import io.mockk.mockkClass
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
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
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import org.vndba.data.session.model.Session

/** TEST-3 and TEST-12: the Repository is a mock, everything else is a fake. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest : KoinTest {
    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(
                settingsFeatureModule,
                module {
                    single<ErrorReporter> { FailingErrorReporter }
                    // Created on the first use, so after `Dispatchers.setMain`.
                    single<AppDispatchers> { TestAppDispatchers() }
                },
            )
        }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    /** Null until the store gives its first value. */
    private val session = MutableStateFlow<Session?>(null)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val sessions = session.filterNotNull()
        declareMock<SessionRepository> { every { session } returns sessions }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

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

    private fun account(
        listRead: Boolean,
        listWrite: Boolean,
    ) = Account("u1", "alice", Permissions(listRead, listWrite))
}

/** Nothing is reported in these tests. */
private object FailingErrorReporter : ErrorReporter {
    override suspend fun capture(throwable: Throwable) = throw AssertionError("Unexpected report", throwable)
}

/** Both dispatchers share the scheduler of `Dispatchers.Main`: create it after `Dispatchers.setMain` (TEST-3). */
@OptIn(ExperimentalCoroutinesApi::class)
private class TestAppDispatchers : AppDispatchers {
    override val io: CoroutineDispatcher = UnconfinedTestDispatcher()
    override val default: CoroutineDispatcher = UnconfinedTestDispatcher()
}
