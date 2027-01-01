package org.vndba.app

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockkClass
import io.mockk.runs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.core.module.dsl.viewModelOf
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
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.Consent
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import org.vndba.data.session.model.Session
import org.vndba.data.vnlist.model.VnListSyncTrigger
import org.vndba.domain.telemetry.UpdateTrackingWithConsentUseCase
import org.vndba.domain.vnlist.SyncVnListUseCase
import org.vndba.domain.vnlist.vnListDomainModule
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** TEST-3 and TEST-12: `MainDispatcherRule`, collection in `backgroundScope`, the Repositories and the use cases are mocks. */
@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest : KoinTest {
    private val errorReporter = RecordingErrorReporter()

    /** The modes given to the system, in order. */
    private val receivedModes = mutableListOf<ThemeMode>()

    /** Thrown by the system after it has received a mode, when a test sets it. */
    private var nightModeFailure: Exception? = null

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(
                vnListDomainModule,
                module {
                    viewModelOf(::AppViewModel)
                    single<ErrorReporter> { errorReporter }
                    single<SystemNightMode> {
                        SystemNightMode { mode ->
                            receivedModes += mode
                            nightModeFailure?.let { throw it }
                        }
                    }
                    // Created on the first use, so after `MainDispatcherRule` has started.
                    single<AppDispatchers> { TestAppDispatchers() }
                },
            )
        }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    private val account = Account("u1", "alice", Permissions(listRead = true, listWrite = true))

    /** Null until the store gives its first value. */
    private val storedSession = MutableStateFlow<Session?>(null)

    /** Null until the store gives its first value. */
    private val storedPreferences = MutableStateFlow<UserPreferences?>(null)

    private val sessionStore = BreakableSource(IllegalStateException("session"))
    private val preferencesStore = BreakableSource(IllegalStateException("preferences"))

    private val defaultTheme = AppTheme(AppThemeMode.System, dynamicColors = true)

    /** The Welcome screen is answered, as in most starts. */
    private val answered = UserPreferences.Default.copy(crashReports = Consent.Denied)

    private lateinit var syncVnList: SyncVnListUseCase

    private lateinit var updateTracking: UpdateTrackingWithConsentUseCase

    @Before
    fun setUp() {
        declareMock<SessionRepository> { every { session } returns sessionStore.flowOf(storedSession.filterNotNull()) }
        storedPreferences.value = answered
        declareMock<PreferencesRepository> { every { preferences } returns preferencesStore.flowOf(storedPreferences.filterNotNull()) }
        syncVnList = declareMock { coEvery { this@declareMock.invoke(any()) } just runs }
        updateTracking = declareMock { coEvery { this@declareMock.invoke(any()) } just runs }
    }

    @Test
    fun theStateIsLoadingBeforeTheFirstCollection() {
        assertEquals(AppUiState(AppScreen.Loading, defaultTheme), get<AppViewModel>().uiState.value)
    }

    @Test
    fun aConnectedSessionStartsAnAutomaticSync() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = get<AppViewModel>()
            var collection = backgroundScope.launch { viewModel.uiState.collect {} }

            storedSession.value = Session.NotConnected
            storedSession.value = Session.Expired(account)
            verifySyncs(0)
            storedSession.value = Session.Connected(account)
            verifySyncs(1)
            storedSession.value = Session.Expired(account)
            verifySyncs(1)
            storedSession.value = Session.Connected(account)
            verifySyncs(2)

            // A short absence, such as a rotation, is not a return to the foreground.
            collection.cancel()
            advanceTimeBy(4_999.milliseconds)
            collection = backgroundScope.launch { viewModel.uiState.collect {} }
            verifySyncs(2)

            collection.cancel()
            advanceTimeBy(5.seconds)
            runCurrent()
            verifySyncs(2)
            backgroundScope.launch { viewModel.uiState.collect {} }
            verifySyncs(3)
        }

    @Test
    fun theGateDoesNotWaitForTheSync() =
        runTest(UnconfinedTestDispatcher()) {
            val failure = IllegalStateException("test")
            coEvery { syncVnList(any()) } coAnswers { awaitCancellation() }
            val viewModel = get<AppViewModel>()
            backgroundScope.launch { viewModel.uiState.collect {} }
            assertEquals(AppUiState(AppScreen.Loading, defaultTheme), viewModel.uiState.value)

            storedSession.value = Session.Connected(account)
            verifySyncs(1)
            assertEquals(AppUiState(AppScreen.Main, defaultTheme), viewModel.uiState.value)

            coEvery { syncVnList(any()) } throws failure
            val another = get<AppViewModel>()
            backgroundScope.launch { another.uiState.collect {} }
            verifySyncs(2)
            assertEquals(AppUiState(AppScreen.Main, defaultTheme), another.uiState.value)
            assertEquals(listOf<Throwable>(failure), errorReporter.captured)
        }

    @Test
    fun theGateWaitsForThePreferences() =
        runTest(UnconfinedTestDispatcher()) {
            storedPreferences.value = null
            storedSession.value = Session.NotConnected
            val states = mutableListOf<AppUiState>()
            val viewModel = get<AppViewModel>()
            backgroundScope.launch { viewModel.uiState.collect { states += it } }
            assertEquals(listOf(AppUiState(AppScreen.Loading, defaultTheme)), states)

            storedPreferences.value = answered.copy(themeMode = ThemeMode.Dark, dynamicColors = false)

            val expected =
                listOf(
                    AppUiState(AppScreen.Loading, defaultTheme),
                    AppUiState(AppScreen.Main, AppTheme(AppThemeMode.Dark, dynamicColors = false)),
                )
            assertEquals(expected, states)
        }

    @Test
    fun theSystemReceivesTheStoredTheme() =
        runTest(UnconfinedTestDispatcher()) {
            val dark = answered.copy(themeMode = ThemeMode.Dark)
            val light = answered.copy(themeMode = ThemeMode.Light)
            storedPreferences.value = dark
            storedSession.value = Session.NotConnected
            val viewModel = get<AppViewModel>()
            val collection = backgroundScope.launch { viewModel.uiState.collect {} }
            assertEquals(listOf(ThemeMode.Dark), receivedModes)

            storedPreferences.value = light
            assertEquals(listOf(ThemeMode.Dark, ThemeMode.Light), receivedModes)
            storedPreferences.value = light.copy(spoilerLevel = SpoilerLevel.All)
            assertEquals(listOf(ThemeMode.Dark, ThemeMode.Light), receivedModes)

            collection.cancel()
            advanceTimeBy(5.seconds)
            runCurrent()
            backgroundScope.launch { viewModel.uiState.collect {} }
            assertEquals(listOf(ThemeMode.Dark, ThemeMode.Light, ThemeMode.Light), receivedModes)
            assertEquals(emptyList<Throwable>(), errorReporter.captured)

            val failure = IllegalStateException("test")
            nightModeFailure = failure
            storedPreferences.value = dark
            assertEquals(listOf<Throwable>(failure), errorReporter.captured)
            assertEquals(AppUiState(AppScreen.Main, dark.toAppTheme()), viewModel.uiState.value)
        }

    @Test
    fun withoutAChoiceTheWelcomeScreenIsShown() =
        runTest(UnconfinedTestDispatcher()) {
            storedPreferences.value = null
            storedSession.value = Session.NotConnected
            val viewModel = get<AppViewModel>()
            backgroundScope.launch { viewModel.uiState.collect {} }
            assertEquals(AppScreen.Loading, viewModel.uiState.value.screen)

            storedPreferences.value = UserPreferences.Default
            assertEquals(AppScreen.Welcome, viewModel.uiState.value.screen)
            coVerify(exactly = 0) { updateTracking(any()) }

            val granted = UserPreferences.Default.copy(crashReports = Consent.Granted)
            storedPreferences.value = granted
            assertEquals(AppScreen.Main, viewModel.uiState.value.screen)
            coVerify(exactly = 1) { updateTracking(true) }

            storedPreferences.value = granted.copy(themeMode = ThemeMode.Dark)
            assertEquals(AppThemeMode.Dark, viewModel.uiState.value.theme.mode)
            coVerify(exactly = 1) { updateTracking(any()) }

            storedPreferences.value = answered
            assertEquals(AppScreen.Main, viewModel.uiState.value.screen)
            coVerify(exactly = 1) { updateTracking(false) }
            coVerify(exactly = 2) { updateTracking(any()) }
        }

    /** `ARCH-STATE-25`, `PROD-7`: a store that cannot be read never holds the splash. */
    @Test
    fun anUnreadableStoreNeverHoldsTheSplash() =
        runTest(UnconfinedTestDispatcher()) {
            sessionStore.breakDown()
            val withoutSession = get<AppViewModel>()
            backgroundScope.launch { withoutSession.uiState.collect {} }
            assertEquals(AppUiState(AppScreen.Main, defaultTheme), withoutSession.uiState.value)
            verifySyncs(0)

            preferencesStore.breakDown()
            val withoutAny = get<AppViewModel>()
            backgroundScope.launch { withoutAny.uiState.collect {} }
            assertEquals("as without a choice", AppUiState(AppScreen.Welcome, defaultTheme), withoutAny.uiState.value)
            assertEquals("the first one keeps its screen", AppScreen.Main, withoutSession.uiState.value.screen)
            assertEquals(setOf("${sessionStore.failure}", "${preferencesStore.failure}"), errorReporter.captured.map { "$it" }.toSet())
        }

    @Test
    fun theScreenDoesNotWaitForPostHog() =
        runTest(UnconfinedTestDispatcher()) {
            coEvery { updateTracking(any()) } coAnswers { awaitCancellation() }
            storedSession.value = Session.NotConnected
            val viewModel = get<AppViewModel>()
            backgroundScope.launch { viewModel.uiState.collect {} }

            coVerify(exactly = 1) { updateTracking(false) }
            assertEquals(AppScreen.Main, viewModel.uiState.value.screen)
        }

    @Test
    fun aFailureOfTheUseCaseIsReported() =
        runTest(UnconfinedTestDispatcher()) {
            val failure = IllegalStateException("test")
            coEvery { updateTracking(any()) } throws failure
            storedSession.value = Session.NotConnected
            val viewModel = get<AppViewModel>()
            backgroundScope.launch { viewModel.uiState.collect {} }

            assertEquals(AppScreen.Main, viewModel.uiState.value.screen)
            assertEquals(listOf<Throwable>(failure), errorReporter.captured)
        }

    /** The number of calls since the start of the test, all of them automatic. */
    private fun verifySyncs(count: Int) {
        coVerify(exactly = count) { syncVnList(VnListSyncTrigger.Automatic) }
        coVerify(exactly = 0) { syncVnList(VnListSyncTrigger.Manual) }
    }
}
