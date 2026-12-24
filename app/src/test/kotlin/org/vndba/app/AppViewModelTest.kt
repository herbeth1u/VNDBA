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
import org.vndba.core.testing.MainDispatcherRule
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import org.vndba.data.session.model.Session
import org.vndba.data.vnlist.model.VnListSyncTrigger
import org.vndba.domain.vnlist.SyncVnListUseCase
import org.vndba.domain.vnlist.vnListDomainModule
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** TEST-3 and TEST-12: `MainDispatcherRule`, collection in `backgroundScope`, the Repository and the use case are mocks. */
@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest : KoinTest {
    private val errorReporter = RecordingErrorReporter()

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

    private lateinit var syncVnList: SyncVnListUseCase

    @Before
    fun setUp() {
        declareMock<SessionRepository> { every { session } returns storedSession.filterNotNull() }
        syncVnList = declareMock { coEvery { this@declareMock.invoke(any()) } just runs }
    }

    @Test
    fun theStateIsLoadingBeforeTheFirstCollection() {
        assertEquals(AppUiState(screen = AppScreen.Loading), get<AppViewModel>().uiState.value)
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
            assertEquals(AppUiState(screen = AppScreen.Loading), viewModel.uiState.value)

            storedSession.value = Session.Connected(account)
            verifySyncs(1)
            assertEquals(AppUiState(screen = AppScreen.Main), viewModel.uiState.value)

            coEvery { syncVnList(any()) } throws failure
            val another = get<AppViewModel>()
            backgroundScope.launch { another.uiState.collect {} }
            verifySyncs(2)
            assertEquals(AppUiState(screen = AppScreen.Main), another.uiState.value)
            assertEquals(listOf<Throwable>(failure), errorReporter.captured)
        }

    /** The number of calls since the start of the test, all of them automatic. */
    private fun verifySyncs(count: Int) {
        coVerify(exactly = count) { syncVnList(VnListSyncTrigger.Automatic) }
        coVerify(exactly = 0) { syncVnList(VnListSyncTrigger.Manual) }
    }
}
