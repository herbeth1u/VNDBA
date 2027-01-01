package org.vndba.feature.vnlist

import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockkClass
import io.mockk.runs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
import org.vndba.core.testing.BreakableSource
import org.vndba.core.testing.MainDispatcherRule
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import org.vndba.data.session.model.Session
import org.vndba.data.vnlist.VnListCriteriaRepository
import org.vndba.data.vnlist.VnListRepository
import org.vndba.data.vnlist.model.VnListCard
import org.vndba.data.vnlist.model.VnListCriteria
import org.vndba.data.vnlist.model.VnListSyncFailure
import org.vndba.data.vnlist.model.VnListSyncState
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.vnlist.SyncVnListUseCase
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import org.vndba.domain.designsystem.R as DesignSystemR

private val SYNCED_AT: Instant = Instant.ofEpochSecond(1_800_000_000)
private val ACCOUNT = Account("u1", "alice", Permissions(listRead = true, listWrite = true))

/** `ARCH-STATE-25`: a source that fails is an error or a banner, and it can be read again. */
@OptIn(ExperimentalCoroutinesApi::class)
class VnListReadFailureTest : KoinTest {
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
                    single<Clock> { Clock.fixed(SYNCED_AT, ZoneOffset.UTC) }
                    // Created on the first use, so after `MainDispatcherRule` has started.
                    single<AppDispatchers> { TestAppDispatchers() }
                },
            )
        }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    private val database = BreakableSource(IllegalStateException("database"))
    private val sessionStore = BreakableSource(IllegalStateException("session"))
    private val storedSession = MutableStateFlow<Session>(Session.NotConnected)
    private val sync = MutableStateFlow(VnListSyncState(isSyncing = false, lastSyncedAt = null, failure = null))
    private val entries = MutableStateFlow(emptyList<VnListCard>())

    @Before
    fun setUp() {
        declareMock<SessionRepository> { every { session } returns sessionStore.flowOf(storedSession) }
        declareMock<RemoteConfigRepository> { every { config } returns MutableStateFlow(RemoteConfig.Default) }
        declareMock<PreferencesRepository> { every { preferences } returns MutableStateFlow(UserPreferences.Default) }
        declareMock<VnListRepository> {
            every { syncState } returns sync
            every { observeCards() } returns database.flowOf(entries)
            every { observeLabels() } returns MutableStateFlow(emptyList())
        }
        declareMock<VnListCriteriaRepository> { every { criteria } returns MutableStateFlow(VnListCriteria.Default) }
        declareMock<SyncVnListUseCase> { coEvery { this@declareMock.invoke(any()) } just runs }
    }

    @After
    fun tearDown() {
        // Their texts: coroutines may copy an exception that crosses a `withContext`.
        assertEquals("what is reported", expectedReports.map { "$it" }, errorReporter.captured.map { "$it" })
    }

    /** The ViewModel of Koin, with its state collected as the Route does it. */
    private fun TestScope.collectedViewModel(): VnListViewModel {
        val viewModel = get<VnListViewModel>()
        backgroundScope.launch { viewModel.uiState.collect {} }
        return viewModel
    }

    /** A connected session whose list is complete. */
    private fun TestScope.connectedViewModel(vararg cards: VnListCard): VnListViewModel {
        storedSession.value = Session.Connected(ACCOUNT)
        sync.value = VnListSyncState(isSyncing = false, lastSyncedAt = SYNCED_AT, failure = null)
        entries.value = cards.toList()
        return collectedViewModel()
    }

    /** `ARCH-STATE-25`: a database that fails before its first answer. */
    @Test
    fun aFailedReadWithoutAListIsAnError() =
        runTest(UnconfinedTestDispatcher()) {
            database.breakDown()
            val viewModel = connectedViewModel(listCard(1))
            expectedReports += database.failure
            val failed = viewModel.uiState.value
            assertEquals(VnListScreenStatus.ReadFailed, failed.status)
            assertEquals(readFailure(DesignSystemR.string.ds_read_failed_message), failed.failure)
            assertTrue(failed.canRefresh)

            storedSession.value = Session.NotConnected
            assertEquals("the session is known", VnListScreenStatus.NotConnected, viewModel.uiState.value.status)
            storedSession.value = Session.Connected(ACCOUNT)

            // It fails again, then it works.
            viewModel.onRefresh()
            expectedReports += database.failure
            assertEquals(VnListScreenStatus.ReadFailed, viewModel.uiState.value.status)
            advanceTimeBy(501.milliseconds)
            database.repair()
            viewModel.onRefresh()
            assertEquals(VnListScreenStatus.Content, viewModel.uiState.value.status)
            assertNull(viewModel.uiState.value.failure)
        }

    /** `ARCH-STATE-25`: the skeleton of a first synchronisation would never end. */
    @Test
    fun aFailedReadDuringTheFirstSynchronisationIsAnError() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()
            storedSession.value = Session.Connected(ACCOUNT)
            sync.value = VnListSyncState(isSyncing = true, lastSyncedAt = null, failure = null)
            assertEquals(VnListScreenStatus.FirstSync, viewModel.uiState.value.status)

            database.breakDown()
            expectedReports += database.failure
            assertEquals(VnListScreenStatus.ReadFailed, viewModel.uiState.value.status)
        }

    /** `ARCH-STATE-25`: the content stays under a banner, also when the app returns from the background. */
    @Test
    fun aFailedReadKeepsTheListUnderABanner() =
        runTest(UnconfinedTestDispatcher()) {
            storedSession.value = Session.Connected(ACCOUNT)
            sync.value = VnListSyncState(isSyncing = false, lastSyncedAt = SYNCED_AT, failure = VnListSyncFailure.Server)
            entries.value = List(3) { listCard(it + 1) }
            val viewModel = get<VnListViewModel>()
            val collection = backgroundScope.launch { viewModel.uiState.collect {} }
            val before = viewModel.uiState.value

            fun assertKept() {
                val shown = viewModel.uiState.value
                assertEquals(VnListScreenStatus.Content, shown.status)
                assertEquals(before.cards, shown.cards)
                assertEquals(before.panel, shown.panel)
                assertEquals(readFailure(DesignSystemR.string.ds_read_failed_stale_message), shown.failure)
                assertEquals("the banner has a label too", 4, shown.indexLabels.size)
            }
            database.breakDown()
            expectedReports += database.failure
            assertKept()

            collection.cancel()
            advanceTimeBy(6.seconds)
            runCurrent()
            backgroundScope.launch { viewModel.uiState.collect {} }
            runCurrent()
            expectedReports += database.failure
            assertKept()

            storedSession.value = Session.Expired(ACCOUNT)
            assertEquals(before.cards, viewModel.uiState.value.cards)
            assertTrue(viewModel.uiState.value.showTokenRejected)
            assertNotNull(viewModel.uiState.value.failure)
            storedSession.value = Session.NotConnected
            assertEquals("never the list of an account that has left", VnListScreenStatus.NotConnected, viewModel.uiState.value.status)
            assertTrue(
                viewModel.uiState.value.cards
                    .isEmpty(),
            )
            storedSession.value = Session.Connected(ACCOUNT)

            database.repair()
            viewModel.onRefresh()
            assertEquals(before.failure, viewModel.uiState.value.failure)
        }

    /** `ARCH-STATE-25`. */
    @Test
    fun anUnreadableSessionIsAnErrorOrABanner() =
        runTest(UnconfinedTestDispatcher()) {
            sessionStore.breakDown()
            val viewModel = connectedViewModel(listCard(1))
            expectedReports += sessionStore.failure
            assertEquals(VnListScreenStatus.ReadFailed, viewModel.uiState.value.status)

            sessionStore.repair()
            viewModel.onRefresh()
            assertEquals(VnListScreenStatus.Content, viewModel.uiState.value.status)
            assertNull(viewModel.uiState.value.failure)

            sessionStore.breakDown()
            expectedReports += sessionStore.failure
            assertEquals(1, viewModel.uiState.value.cards.size)
            assertEquals(readFailure(DesignSystemR.string.ds_read_failed_stale_message), viewModel.uiState.value.failure)
        }

    private fun readFailure(message: Int) = VnListFailureUi(isOffline = false, UiText.Resource(DesignSystemR.string.ds_read_failed_title), UiText.Resource(message))
}
