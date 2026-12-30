package org.vndba.feature.vnlist

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockkClass
import io.mockk.runs
import io.mockk.verify
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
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
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.ViolenceLevel
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import org.vndba.data.session.model.Session
import org.vndba.data.vnlist.VnListCriteriaRepository
import org.vndba.data.vnlist.VnListRepository
import org.vndba.data.vnlist.model.SortDirection
import org.vndba.data.vnlist.model.VnLabel
import org.vndba.data.vnlist.model.VnListCard
import org.vndba.data.vnlist.model.VnListCriteria
import org.vndba.data.vnlist.model.VnListSort
import org.vndba.data.vnlist.model.VnListStatus
import org.vndba.data.vnlist.model.VnListSyncFailure
import org.vndba.data.vnlist.model.VnListSyncState
import org.vndba.data.vnlist.model.VnListSyncTrigger
import org.vndba.data.vnlist.model.VoteSelection
import org.vndba.data.vnlist.model.WishlistGroup
import org.vndba.data.vnlist.model.voteChip
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.vnlist.SyncVnListUseCase
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.VnImage
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val NOW: Instant = Instant.ofEpochSecond(1_800_000_000)
private val SYNCED_AT: Instant = NOW.minusSeconds(60)
private val ACCOUNT = Account("u1", "alice", Permissions(listRead = true, listWrite = true))

/** TEST-3 and TEST-12: the Repositories and the use case are mocks, everything else is a fake. */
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
    private val entries = MutableStateFlow(emptyList<VnListCard>())
    private val labels = MutableStateFlow(listOf(label(1, "Playing"), label(2, "Finished"), label(12, "Favourites"), label(10, "Owned")))
    private val criteria = MutableStateFlow(VnListCriteria.Default)
    private val preferences = MutableStateFlow(UserPreferences.Default)
    private val remoteConfig = MutableStateFlow<RemoteConfig?>(RemoteConfig.Default)

    /** How many times the cards and the labels were read. */
    private var reads = 0

    private lateinit var vnListRepository: VnListRepository
    private lateinit var criteriaRepository: VnListCriteriaRepository
    private lateinit var syncVnList: SyncVnListUseCase

    @Before
    fun setUp() {
        declareMock<SessionRepository> { every { session } returns storedSession.filterNotNull() }
        declareMock<RemoteConfigRepository> { every { config } returns remoteConfig.filterNotNull() }
        declareMock<PreferencesRepository> { every { preferences } returns this@VnListViewModelTest.preferences }
        vnListRepository =
            declareMock {
                every { syncState } returns sync
                every { observeCards() } returns entries.onStart { reads++ }
                every { observeLabels() } returns labels.onStart { reads++ }
            }
        criteriaRepository =
            declareMock {
                every { criteria } returns this@VnListViewModelTest.criteria
                coEvery { update(any()) } coAnswers { store(firstArg()) }
            }
        syncVnList = declareMock { coEvery { this@declareMock.invoke(any()) } just runs }
    }

    @After
    fun tearDown() {
        // Their texts: coroutines may copy an exception that crosses a `withContext`.
        assertEquals("what is reported", expectedReports.map { "$it" }, errorReporter.captured.map { "$it" })
    }

    private fun store(transform: (VnListCriteria) -> VnListCriteria) = criteria.update(transform)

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

    @Test
    fun everyStatusOfAConnectedSession() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()
            assertEquals(stateOf(VnListScreenStatus.Loading), viewModel.uiState.value)

            // Whatever the list is, a session that is not connected shows nothing of it.
            entries.value = cards(3)
            sync.value = VnListSyncState(isSyncing = true, lastSyncedAt = SYNCED_AT, failure = VnListSyncFailure.Server)
            storedSession.value = Session.NotConnected
            assertEquals(stateOf(VnListScreenStatus.NotConnected), viewModel.uiState.value)

            storedSession.value = Session.Connected(ACCOUNT)
            val offline = VnListSyncFailure.Offline
            for (failure in listOf(null, offline)) {
                for (isSyncing in listOf(false, true)) {
                    val complete = VnListSyncState(isSyncing, SYNCED_AT, failure)
                    val partial = VnListSyncState(isSyncing, lastSyncedAt = null, failure)
                    viewModel.assertShows(VnListScreenStatus.Empty, complete, count = 0)
                    viewModel.assertShows(VnListScreenStatus.Content, complete, count = 1)
                    viewModel.assertShows(VnListScreenStatus.Content, partial, count = 1)
                }
                viewModel.assertShows(VnListScreenStatus.FirstSync, VnListSyncState(true, null, failure), count = 0)
            }
            viewModel.assertShows(VnListScreenStatus.FirstSync, VnListSyncState(false, null, null), count = 0)
            viewModel.assertShows(VnListScreenStatus.FirstSyncFailed, VnListSyncState(false, null, offline), count = 0)
        }

    @Test
    fun anExpiredSessionKeepsTheList() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()
            val limited = ACCOUNT.copy(permissions = Permissions(listRead = false, listWrite = true))
            storedSession.value = Session.Expired(limited)
            sync.value = VnListSyncState(isSyncing = false, lastSyncedAt = null, failure = VnListSyncFailure.Server)
            assertEquals(stateOf(VnListScreenStatus.TokenRejected), viewModel.uiState.value)

            entries.value = cards(3)

            val shown = viewModel.uiState.value
            assertEquals(VnListScreenStatus.Content, shown.status)
            assertEquals(3, shown.cards.size)
            assertTrue(shown.showTokenRejected)
            assertFalse(shown.canRefresh)
            assertFalse(shown.showLimitedAccess)
            assertNull(shown.failure)
            assertNull(shown.incomplete)
            assertEquals("the banner has a label too", 4, shown.indexLabels.size)
        }

    @Test
    fun anIncompleteListSaysSo() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = connectedViewModel(listCard(1))
            assertNull(viewModel.uiState.value.incomplete)

            for ((isSyncing, text) in listOf(true to R.string.vnlist_downloading_rest, false to R.string.vnlist_incomplete)) {
                sync.value = VnListSyncState(isSyncing, lastSyncedAt = null, failure = null)
                assertEquals(UiText.Resource(text), viewModel.uiState.value.incomplete)
                assertEquals("the line has a label too", 2, viewModel.uiState.value.indexLabels.size)
                sync.value = VnListSyncState(isSyncing, lastSyncedAt = SYNCED_AT, failure = null)
                assertNull(viewModel.uiState.value.incomplete)
            }
        }

    @Test
    fun theCountIsTheNumberOfCards() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = connectedViewModel()
            for ((count, number) in listOf(1 to "1", 2 to "2", 1_250 to "1,250")) {
                entries.value = cards(count)
                viewModel.assertCount(count, number)
            }

            // "VN 12", "VN 120" to "VN 129" and "VN 1200" to "VN 1250", then "VN 112", "VN 212" and so on.
            viewModel.type("12")
            val withText = (1..1_250).filter { "12" in "$it" }
            viewModel.assertCount(withText.size, "${withText.size}")
            // The even ids are finished.
            viewModel.onPanelAction(VnListPanelAction.ToggleStatus(VnListStatusOption.Finished))
            val withBoth = withText.filter { it % 2 == 0 }
            viewModel.assertCount(withBoth.size, "${withBoth.size}")

            viewModel.type("nothing has this title")
            viewModel.assertCount(0, "0")
            assertEquals("the list is not empty", VnListScreenStatus.Content, viewModel.uiState.value.status)
        }

    @Test
    fun theTextFiltersTheTwoTitles() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel =
                connectedViewModel(
                    listCard(4, title = "CLANNAD", alttitle = "クラナド"),
                    listCard(17, title = "Ever17", notes = "a secret note"),
                )
            for ((text, ids) in listOf("clan" to listOf("v4"), "  clan " to listOf("v4"), "ラナ" to listOf("v4"), "secret" to emptyList())) {
                viewModel.type(text)
                assertEquals(
                    text,
                    ids,
                    viewModel.uiState.value.cards
                        .map { it.id },
                )
            }
        }

    @Test
    fun eachActionChangesTheCriteria() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = connectedViewModel(listCard(1))
            val start = VnListCriteria.Default
            val chips =
                listOf(
                    VnListPanelAction.ToggleStatus(VnListStatusOption.Stalled) to start.copy(status = VnListStatus.Stalled),
                    VnListPanelAction.ToggleWishlist(VnListWishlistOption.Blacklist) to start.copy(wishlist = WishlistGroup.Blacklist),
                    VnListPanelAction.ToggleAnyVote to start.copy(votes = setOf(VoteSelection.AnyVote)),
                    VnListPanelAction.ToggleNoVote to start.copy(votes = setOf(VoteSelection.NoVote)),
                    VnListPanelAction.ToggleVote(8) to start.copy(votes = setOf(VoteSelection.Range(80, 89))),
                    VnListPanelAction.ToggleLabel(12) to start.copy(customLabelIds = setOf(12)),
                )
            for ((action, expected) in chips) {
                viewModel.onPanelAction(action)
                assertEquals("$action", expected, criteria.value)
                viewModel.onPanelAction(action)
                assertEquals("$action again", start, criteria.value)
            }

            // One status replaces the other, and the votes add up.
            viewModel.onPanelAction(VnListPanelAction.ToggleStatus(VnListStatusOption.Playing))
            viewModel.onPanelAction(VnListPanelAction.ToggleStatus(VnListStatusOption.Finished))
            viewModel.onPanelAction(VnListPanelAction.ToggleVote(9))
            viewModel.onPanelAction(VnListPanelAction.ToggleVote(10))
            val filtered = start.copy(status = VnListStatus.Finished, votes = setOf(voteChip(9), voteChip(10)))
            assertEquals(filtered, criteria.value)

            viewModel.onPanelAction(VnListPanelAction.SelectDirection(VnListDirectionOption.Descending))
            val sorts =
                mapOf(
                    VnListSortOption.Id to VnListSort.Id,
                    VnListSortOption.Title to VnListSort.TitleRomanized,
                    VnListSortOption.ReleaseDate to VnListSort.ReleaseDate,
                    VnListSortOption.Length to VnListSort.Length,
                    VnListSortOption.Popularity to VnListSort.Popularity,
                    VnListSortOption.Rating to VnListSort.Rating,
                    VnListSortOption.Status to VnListSort.Status,
                    VnListSortOption.Vote to VnListSort.Vote,
                )
            assertEquals(VnListSortOption.entries.toSet(), sorts.keys)
            for ((option, sort) in sorts) {
                viewModel.onPanelAction(VnListPanelAction.SelectSort(option))
                assertEquals(filtered.copy(sort = sort, direction = SortDirection.Descending), criteria.value)
                assertEquals(option, viewModel.panel().sort)
                assertEquals(VnListDirectionOption.Descending, viewModel.panel().direction)
            }

            viewModel.onPanelAction(VnListPanelAction.ClearFilters)
            assertEquals(VnListCriteria(VnListSort.Vote, SortDirection.Descending), criteria.value)
        }

    @Test
    fun everyChipIsConvertedBothWays() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = connectedViewModel(listCard(1))
            for ((option, status) in VnListStatusOption.entries.zip(VnListStatus.entries)) {
                viewModel.onPanelAction(VnListPanelAction.ToggleStatus(option))
                assertEquals(option.name, status, criteria.value.status)
                assertEquals(status.name, option, viewModel.panel().status)
            }
            for ((option, wishlist) in VnListWishlistOption.entries.zip(WishlistGroup.entries)) {
                viewModel.onPanelAction(VnListPanelAction.ToggleWishlist(option))
                assertEquals(option.name, wishlist, criteria.value.wishlist)
                assertEquals(wishlist.name, option, viewModel.panel().wishlist)
            }
            for ((option, direction) in VnListDirectionOption.entries.zip(SortDirection.entries)) {
                viewModel.onPanelAction(VnListPanelAction.SelectDirection(option))
                assertEquals(option.name, direction, criteria.value.direction)
                assertEquals(direction.name, option, viewModel.panel().direction)
            }
        }

    @Test
    fun theActiveFiltersAreCounted() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = connectedViewModel(listCard(1, labelIds = listOf(12)), listCard(2))
            viewModel.onPanelAction(VnListPanelAction.SelectSort(VnListSortOption.Vote))
            viewModel.type("VN")
            assertNull("neither the sort nor the text", viewModel.panel().activeFilters)

            // VNDB no longer returns the label 11.
            criteria.value = VnListCriteria(customLabelIds = setOf(11))
            assertNull(viewModel.panel().activeFilters)
            assertEquals(2, viewModel.uiState.value.cards.size)

            criteria.value = VnListCriteria(customLabelIds = setOf(11, 12))
            assertEquals(activeFilters(1), viewModel.panel().activeFilters)
            assertEquals(
                listOf("v1"),
                viewModel.uiState.value.cards
                    .map { it.id },
            )
            assertEquals(
                listOf(VnListLabelUi(10, "Owned", isSelected = false), VnListLabelUi(12, "Favourites", isSelected = true)),
                viewModel.panel().customLabels,
            )

            criteria.value =
                VnListCriteria(
                    status = VnListStatus.Playing,
                    wishlist = WishlistGroup.Wishlist,
                    votes = setOf(VoteSelection.AnyVote, VoteSelection.NoVote, voteChip(8)),
                    customLabelIds = setOf(10, 12),
                )
            val panel = viewModel.panel()
            assertEquals(activeFilters(7), panel.activeFilters)
            assertEquals(VnListStatusOption.Playing, panel.status)
            assertEquals(VnListWishlistOption.Wishlist, panel.wishlist)
            assertTrue(panel.isAnyVoteSelected && panel.isNoVoteSelected)
            assertEquals(listOf(8), panel.votes.filter { it.isSelected }.map { it.number })
        }

    @Test
    fun clearingTheEmptyResultKeepsTheSort() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = connectedViewModel(listCard(1))
            val sort = VnListCriteria(VnListSort.Vote, SortDirection.Descending)
            criteria.value = sort.copy(status = VnListStatus.Dropped, votes = setOf(voteChip(3)))
            viewModel.type("nothing")
            assertEquals(0, viewModel.uiState.value.cards.size)

            viewModel.onClearTextAndFilters()
            Snapshot.sendApplyNotifications()

            assertEquals(
                "",
                viewModel.query.value.text
                    .toString(),
            )
            assertEquals(sort, criteria.value)
            assertEquals(1, viewModel.uiState.value.cards.size)
        }

    @Test
    fun fastActionsKeepTheirOrder() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = connectedViewModel(listCard(1))
            val gate = CompletableDeferred<Unit>()
            val stored = mutableListOf<VnListSort>()
            coEvery { criteriaRepository.update(any()) } coAnswers {
                gate.await()
                store(firstArg())
                stored += criteria.value.sort
            }

            for (sort in listOf(VnListSortOption.Title, VnListSortOption.Vote, VnListSortOption.Id)) {
                viewModel.onPanelAction(VnListPanelAction.SelectSort(sort))
            }
            assertEquals(emptyList<VnListSort>(), stored)
            coVerify(exactly = 1) { criteriaRepository.update(any()) }
            gate.complete(Unit)

            assertEquals(listOf(VnListSort.TitleRomanized, VnListSort.Vote, VnListSort.Id), stored)
            assertEquals(VnListSortOption.Id, viewModel.panel().sort)
        }

    @Test
    fun aFailedChoiceIsReportedOnce() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = connectedViewModel(listCard(1))
            val failure = IOException("test")
            coEvery { criteriaRepository.update(any()) } throws failure

            viewModel.onPanelAction(VnListPanelAction.SelectSort(VnListSortOption.Vote))

            assertEquals(VnListSortOption.Status, viewModel.panel().sort)
            expectedReports += failure

            coEvery { criteriaRepository.update(any()) } coAnswers { store(firstArg()) }
            viewModel.onPanelAction(VnListPanelAction.SelectSort(VnListSortOption.Rating))
            assertEquals(VnListSortOption.Rating, viewModel.panel().sort)
        }

    @Test
    fun theTitleFollowsTheLanguage() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = connectedViewModel(listCard(1, title = "A", alttitle = "い"), listCard(2, title = "B", alttitle = "あ"))
            viewModel.onPanelAction(VnListPanelAction.SelectSort(VnListSortOption.Title))
            assertEquals(
                listOf("A", "B"),
                viewModel.uiState.value.cards
                    .map { it.title },
            )
            assertEquals(listOf(UiText.Plain("A"), UiText.Plain("B")), viewModel.uiState.value.indexLabels)

            preferences.update { it.copy(titlesLanguage = TitlesLanguage.Original) }

            assertEquals(
                listOf("あ", "い"),
                viewModel.uiState.value.cards
                    .map { it.title },
            )
            assertEquals(listOf(UiText.Plain("あ"), UiText.Plain("い")), viewModel.uiState.value.indexLabels)
            assertEquals(VnListSortOption.Title, viewModel.panel().sort)
            coVerify(exactly = 1) { criteriaRepository.update(any()) }
        }

    @Test
    fun theBlurFollowsTheTwoLevels() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel =
                connectedViewModel(
                    listCard(1, image = image("scored", score = 1.0)),
                    listCard(2, image = image("unscored", score = null)),
                    listCard(3),
                )

            fun covers() =
                viewModel.uiState.value.cards
                    .sortedBy { it.id }
                    .map { it.coverUrl to it.isCoverBlurred }
            assertEquals(listOf("scored" to true, "unscored" to true, null to false), covers())

            preferences.update { it.copy(sexualLevel = SexualLevel.Suggestive) }
            assertEquals("the violence still blurs it", true, covers().first().second)
            preferences.update { it.copy(violenceLevel = ViolenceLevel.Violent) }
            assertEquals(listOf("scored" to false, "unscored" to true, null to false), covers())
            preferences.update { it.copy(sexualLevel = SexualLevel.Explicit, violenceLevel = ViolenceLevel.Brutal) }
            assertEquals(listOf("scored" to false, "unscored" to false, null to false), covers())
        }

    @Test
    fun aChangeOfTheSelectionReadsNothingAgain() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = connectedViewModel(listCard(1), listCard(2, labelIds = listOf(2)))
            val before = viewModel.uiState.value

            viewModel.type("VN 2")
            viewModel.onPanelAction(VnListPanelAction.SelectSort(VnListSortOption.Id))
            viewModel.onPanelAction(VnListPanelAction.ToggleStatus(VnListStatusOption.Finished))

            val after = viewModel.uiState.value
            assertEquals(listOf("v2"), after.cards.map { it.id })
            assertTrue("the list goes to its top", before.selectionKey != after.selectionKey)
            assertSame("the card is not prepared again", before.cards.single { it.id == "v2" }, after.cards.single())
            verify(exactly = 1) { vnListRepository.observeCards() }
            verify(exactly = 1) { vnListRepository.observeLabels() }
            assertEquals("one read of the cards and one of the labels", 2, reads)
            coVerify(exactly = 0) { syncVnList(any()) }
        }

    @Test
    fun theBannersFollowTheFailureAndThePermission() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()
            storedSession.value = Session.Connected(ACCOUNT)
            entries.value = cards(5)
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
                entries.value = emptyList()
                val firstFailed = shown.copy(message = UiText.Resource(R.string.vnlist_first_sync_failed_message))
                assertEquals(firstFailed, viewModel.uiState.value.failure)
                entries.value = cards(5)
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
            val viewModel = connectedViewModel(listCard(1), listCard(2))
            sync.value = VnListSyncState(isSyncing = false, SYNCED_AT, VnListSyncFailure.Server)
            val before = viewModel.uiState.value
            assertNotNull(before.panel)

            viewModel.onRefresh()
            val during = viewModel.uiState.value
            assertTrue(during.isRefreshing)
            assertSame(before.cards, during.cards)
            assertSame(before.indexLabels, during.indexLabels)
            assertSame(before.panel, during.panel)
            assertSame(before.failure, during.failure)

            // The indicator belongs to a connected session.
            storedSession.value = Session.Expired(ACCOUNT)
            assertFalse(viewModel.uiState.value.isRefreshing)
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
        state: VnListSyncState,
        count: Int,
    ) {
        sync.value = state
        entries.value = cards(count)
        val shown = uiState.value
        assertEquals("$state, $count entries", status, shown.status)
        assertEquals("$state, $count entries", count, shown.cards.size)
        assertEquals("$state, $count entries", status == VnListScreenStatus.Content, shown.panel != null)
        assertTrue("$state, $count entries", shown.canRefresh)
    }

    private fun VnListViewModel.assertCount(
        count: Int,
        number: String,
    ) {
        assertEquals(count, uiState.value.cards.size)
        assertEquals(number, panel().countNumber)
        assertEquals(UiText.Plural(R.plurals.vnlist_found, quantity = count, args = persistentListOf(number)), panel().count)
    }

    private fun VnListViewModel.panel(): VnListPanelUi = checkNotNull(uiState.value.panel)

    private val VnListPanelUi.sort get() = sorts.single { it.isSelected }.option

    private val VnListPanelUi.direction get() = directions.single { it.isSelected }.option

    private val VnListPanelUi.status get() = statuses.single { it.isSelected }.option

    private val VnListPanelUi.wishlist get() = wishlists.single { it.isSelected }.option

    /** Without the Compose runtime, nothing else tells `snapshotFlow` that the text has changed. */
    private fun VnListViewModel.type(text: String) {
        query.value.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
    }

    /** The even ids are finished, the others are played. */
    private fun cards(count: Int): List<VnListCard> = (1..count).map { listCard(it, labelIds = listOf(if (it % 2 == 0) 2 else 1)) }

    private fun label(
        id: Int,
        name: String,
    ) = VnLabel(LabelId.of(id), isPrivate = false, label = name, count = 1)

    private fun image(
        thumbnail: String,
        score: Double?,
    ) = VnImage(
        id = null,
        url = null,
        thumbnail = thumbnail,
        size = null,
        thumbnailSize = null,
        sexual = score,
        violence = score,
        votecount = null,
    )

    private fun activeFilters(count: Int): UiText = UiText.Plural(R.plurals.vnlist_active_filters, count, persistentListOf("$count"))

    private fun lastSynced(): UiText = UiText.Resource(R.string.vnlist_last_synced, persistentListOf(SYNCED_AT.formatTimeOrDateTime(NOW, ZoneId.systemDefault())))
}
