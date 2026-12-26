package org.vndba.feature.vnlist

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockkClass
import io.mockk.runs
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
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
import org.vndba.core.common.formatTimeOrDateTime
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.testing.MainDispatcherRule
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import org.vndba.data.session.model.Session
import org.vndba.data.vnlist.VnListRepository
import org.vndba.data.vnlist.model.VnListSyncFailure
import org.vndba.data.vnlist.model.VnListSyncState
import org.vndba.data.vnlist.model.VnListSyncTrigger
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.vnlist.SyncVnListUseCase
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val NOW: Instant = Instant.ofEpochSecond(1_800_000_000)
private val SYNCED_AT: Instant = NOW.minusSeconds(60)
private val ACCOUNT = Account("u1", "alice", Permissions(listRead = true, listWrite = true))

/** TEST-3 and TEST-12: the three Repositories and the use case are mocks, everything else is a fake. */
@OptIn(ExperimentalCoroutinesApi::class)
class VnListViewModelTest : KoinTest {
    private val errorReporter = RecordingErrorReporter()

    /** What the test expects to be reported. */
    private val expectedReports = mutableListOf<Throwable>()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(
                vnListFeatureModule,
                module {
                    single<ErrorReporter> { errorReporter }
                    single<Clock> { Clock.fixed(NOW, ZoneOffset.UTC) }
                    // Created on the first use, so after `MainDispatcherRule` has started.
                    single<AppDispatchers> { TestAppDispatchers() }
                },
            )
        }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    /** Null until the store gives its first value. */
    private val storedSession = MutableStateFlow<Session?>(null)
    private val sync = MutableStateFlow(VnListSyncState(isSyncing = false, lastSyncedAt = null, failure = null))
    private val entries = MutableStateFlow(0)
    private val remoteConfig = MutableStateFlow<RemoteConfig?>(RemoteConfig.Default)

    private lateinit var syncVnList: SyncVnListUseCase

    @Before
    fun setUp() {
        declareMock<SessionRepository> { every { session } returns storedSession.filterNotNull() }
        declareMock<RemoteConfigRepository> { every { config } returns remoteConfig.filterNotNull() }
        declareMock<VnListRepository> {
            every { syncState } returns sync
            every { observeEntryCount() } returns entries
        }
        syncVnList = declareMock { coEvery { this@declareMock.invoke(any()) } just runs }
    }

    @After
    fun tearDown() {
        assertEquals("what is reported", expectedReports, errorReporter.captured)
    }

    /** The ViewModel of Koin, with its state collected as the Route does it. */
    private fun TestScope.collectedViewModel(): VnListViewModel {
        val viewModel = get<VnListViewModel>()
        backgroundScope.launch { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun everyStatusOfAConnectedSession() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()
            assertEquals(stateOf(VnListScreenStatus.Loading), viewModel.uiState.value)

            // Whatever the list is, a session that is not connected shows nothing of it.
            entries.value = 3
            sync.value = VnListSyncState(isSyncing = true, lastSyncedAt = SYNCED_AT, failure = VnListSyncFailure.Server)
            storedSession.value = Session.NotConnected
            assertEquals(stateOf(VnListScreenStatus.NotConnected), viewModel.uiState.value)
            storedSession.value = Session.Expired(ACCOUNT)
            assertEquals(stateOf(VnListScreenStatus.TokenRejected), viewModel.uiState.value)

            storedSession.value = Session.Connected(ACCOUNT)
            val offline = VnListSyncFailure.Offline
            val rest = UiText.Resource(R.string.vnlist_downloading_rest)
            val incomplete = UiText.Resource(R.string.vnlist_incomplete)
            for (failure in listOf(null, offline)) {
                for (isSyncing in listOf(false, true)) {
                    val complete = VnListSyncState(isSyncing, SYNCED_AT, failure)
                    val partial = VnListSyncState(isSyncing, lastSyncedAt = null, failure)
                    viewModel.assertShows(VnListScreenStatus.Empty, detail = null, complete, count = 0)
                    viewModel.assertShows(VnListScreenStatus.Content, lastSynced(), complete, count = 1)
                    viewModel.assertShows(VnListScreenStatus.Content, if (isSyncing) rest else incomplete, partial, count = 1)
                }
                viewModel.assertShows(VnListScreenStatus.FirstSync, detail = null, VnListSyncState(true, null, failure), count = 0)
            }
            viewModel.assertShows(VnListScreenStatus.FirstSync, detail = null, VnListSyncState(false, null, null), count = 0)
            viewModel.assertShows(VnListScreenStatus.FirstSyncFailed, detail = null, VnListSyncState(false, null, offline), count = 0)

            for ((count, text) in listOf(1 to "1", 2 to "2", 1_250 to "1,250")) {
                entries.value = count
                val expected = UiText.Plural(R.plurals.vnlist_count, quantity = count, args = persistentListOf(text))
                assertEquals(expected, viewModel.uiState.value.count)
            }
        }

    @Test
    fun theBannersFollowTheFailureAndThePermission() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()
            storedSession.value = Session.Connected(ACCOUNT)
            entries.value = 5
            val titles =
                listOf(
                    VnListSyncFailure.Offline to R.string.vnlist_failure_offline_title,
                    VnListSyncFailure.RateLimited to R.string.vnlist_failure_rate_limited_title,
                    VnListSyncFailure.Server to R.string.vnlist_failure_server_title,
                    VnListSyncFailure.Unexpected to R.string.vnlist_failure_unexpected_title,
                )
            assertEquals(VnListSyncFailure.entries, titles.map { it.first })

            for ((failure, title) in titles) {
                val isOffline = failure == VnListSyncFailure.Offline
                val shown = VnListFailureUi(isOffline, UiText.Resource(title), lastSynced())

                sync.value = VnListSyncState(isSyncing = false, SYNCED_AT, failure)
                assertEquals(shown, viewModel.uiState.value.failure)
                sync.value = VnListSyncState(isSyncing = true, SYNCED_AT, failure)
                assertEquals("it stays during the next run", shown, viewModel.uiState.value.failure)
                sync.value = VnListSyncState(isSyncing = false, SYNCED_AT, failure = null)
                assertNull("it goes with the success", viewModel.uiState.value.failure)

                sync.value = VnListSyncState(isSyncing = false, lastSyncedAt = null, failure)
                val incomplete = shown.copy(message = UiText.Resource(R.string.vnlist_incomplete_short))
                assertEquals(incomplete, viewModel.uiState.value.failure)
                entries.value = 0
                val firstFailed = shown.copy(message = UiText.Resource(R.string.vnlist_first_sync_failed_message))
                assertEquals(firstFailed, viewModel.uiState.value.failure)
                entries.value = 5
            }

            val limited = ACCOUNT.copy(permissions = Permissions(listRead = false, listWrite = true))
            val sessions =
                listOf(
                    Session.Connected(ACCOUNT) to false,
                    Session.Connected(limited) to true,
                    Session.Expired(limited) to false,
                    Session.Connected(limited) to true,
                    Session.NotConnected to false,
                )
            for ((session, isShown) in sessions) {
                storedSession.value = session
                assertEquals("$session", isShown, viewModel.uiState.value.showLimitedAccess)
            }
        }

    @Test
    fun oneRefreshRunsAtATime() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()
            storedSession.value = Session.Connected(ACCOUNT)
            val isRefreshing = { viewModel.uiState.value.isRefreshing }
            assertFalse(isRefreshing())

            // The use case returns at once: the indicator stays for 500 ms.
            viewModel.onRefresh()
            viewModel.onRefresh()
            coVerify(exactly = 1) { syncVnList(VnListSyncTrigger.Manual) }
            advanceTimeBy(499.milliseconds)
            assertTrue(isRefreshing())
            advanceTimeBy(1.milliseconds)
            runCurrent()
            assertFalse(isRefreshing())

            // It is longer than 500 ms: the indicator stays until its end.
            val end = CompletableDeferred<Unit>()
            coEvery { syncVnList(any()) } coAnswers { end.await() }
            viewModel.onRefresh()
            advanceTimeBy(10.seconds)
            viewModel.onRefresh()
            assertTrue(isRefreshing())
            end.complete(Unit)
            assertFalse(isRefreshing())
            coVerify(exactly = 2) { syncVnList(VnListSyncTrigger.Manual) }

            val failure = IllegalStateException("test")
            coEvery { syncVnList(any()) } throws failure
            viewModel.onRefresh()
            assertTrue(isRefreshing())
            advanceTimeBy(500.milliseconds)
            runCurrent()
            assertFalse(isRefreshing())
            expectedReports += failure
            coVerify(exactly = 0) { syncVnList(VnListSyncTrigger.Automatic) }
        }

    @Test
    fun aRefreshDoesNotPrepareTheTextsAgain() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()
            storedSession.value = Session.Connected(ACCOUNT)
            sync.value = VnListSyncState(isSyncing = false, SYNCED_AT, VnListSyncFailure.Server)
            entries.value = 5
            val before = viewModel.uiState.value
            assertNotNull(before.count)

            viewModel.onRefresh()
            val during = viewModel.uiState.value
            assertTrue(during.isRefreshing)
            assertSame(before.count, during.count)
            assertSame(before.detail, during.detail)
            assertSame(before.failure, during.failure)

            // The indicator belongs to a connected session.
            storedSession.value = Session.Expired(ACCOUNT)
            assertEquals(stateOf(VnListScreenStatus.TokenRejected), viewModel.uiState.value)
        }

    @Test
    fun theTokenPageFollowsTheRemoteConfiguration() =
        runTest(UnconfinedTestDispatcher()) {
            storedSession.value = Session.Expired(ACCOUNT)
            remoteConfig.value = null
            val viewModel = collectedViewModel()
            assertEquals("before the file is read", "https://vndb.org/u/tokens", viewModel.uiState.value.tokenPageUrl)

            remoteConfig.value = RemoteConfig.Default.copy(tokenPageUrl = "https://beta.vndb.org/tokens")

            assertEquals("https://beta.vndb.org/tokens", viewModel.uiState.value.tokenPageUrl)
        }

    private fun stateOf(status: VnListScreenStatus) = VnListUiState(status, tokenPageUrl = RemoteConfig.Default.tokenPageUrl)

    private fun VnListViewModel.assertShows(
        status: VnListScreenStatus,
        detail: UiText?,
        state: VnListSyncState,
        count: Int,
    ) {
        sync.value = state
        entries.value = count
        val shown = uiState.value
        assertEquals("$state, $count entries", status, shown.status)
        assertEquals("$state, $count entries", detail, shown.detail)
        assertEquals("$state, $count entries", status == VnListScreenStatus.Content, shown.count != null)
    }

    private fun lastSynced(): UiText = UiText.Resource(R.string.vnlist_last_synced, persistentListOf(SYNCED_AT.formatTimeOrDateTime(NOW, ZoneId.systemDefault())))
}
