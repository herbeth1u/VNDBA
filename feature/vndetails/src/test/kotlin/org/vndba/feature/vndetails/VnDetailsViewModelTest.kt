package org.vndba.feature.vndetails

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockkClass
import io.mockk.runs
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.get
import org.koin.test.mock.MockProviderRule
import org.koin.test.mock.declareMock
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.media.DownloadImageUseCase
import org.vndba.core.media.ShareImageUseCase
import org.vndba.core.network.NetworkException
import org.vndba.core.testing.BreakableSource
import org.vndba.core.testing.MainDispatcherRule
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import org.vndba.data.character.CharacterRepository
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.release.ReleaseRepository
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import org.vndba.data.session.model.Session
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.data.vndetails.model.VnDetails
import org.vndba.data.vndetails.model.VnNotFoundException
import org.vndba.data.vnlist.VnListRepository
import org.vndba.data.vnlist.model.VnLabel
import org.vndba.data.vnlist.model.VnListEntry
import org.vndba.data.vnlist.model.VnListSyncState
import org.vndba.domain.designsystem.gallery.GalleryMessageUiState
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.page.PageFailureUi
import org.vndba.domain.designsystem.page.PageStatus
import org.vndba.domain.designsystem.text.FormattedTextUi
import org.vndba.domain.designsystem.text.TextPassageUi
import org.vndba.domain.designsystem.text.TextRunUi
import org.vndba.domain.designsystem.text.TextStyleUi
import org.vndba.domain.vnformatting.toUi
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.VnId
import java.io.IOException
import java.time.Instant
import org.vndba.domain.vnformatting.R as FormattingR

private val V17 = VnId(17)
private val ACCOUNT = Account("u1", "alice", Permissions(listRead = true, listWrite = true))
private val NOT_SYNCED = VnListSyncState(isSyncing = false, lastSyncedAt = null, failure = null)
private val SYNCED = NOT_SYNCED.copy(lastSyncedAt = Instant.ofEpochSecond(1_800_000_000))

/** TEST-3 and TEST-12: the Repositories and the two use cases of the images are mocks, everything else is real. */
@OptIn(ExperimentalCoroutinesApi::class)
class VnDetailsViewModelTest : KoinTest {
    private val errorReporter = RecordingErrorReporter()

    /** What the test expects to be reported. */
    private val expectedReports = mutableListOf<Throwable>()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(
                vnDetailsFeatureModule,
                module {
                    single<ErrorReporter> { errorReporter }
                    // Created on the first use, so after `MainDispatcherRule` has started.
                    single<AppDispatchers> { TestAppDispatchers() }
                },
            )
        }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    /** An answer of the database. */
    private class Copy(
        val details: VnDetails?,
    )

    /** Null until the database has answered. */
    private val database = MutableStateFlow<Copy?>(Copy(null))
    private val detailsSource = BreakableSource(IllegalStateException("details"))
    private val listSource = BreakableSource(IllegalStateException("list"))
    private val session = MutableStateFlow<Session>(Session.NotConnected)
    private val entry = MutableStateFlow<VnListEntry?>(null)
    private val labels = MutableStateFlow(emptyList<VnLabel>())
    private val sync = MutableStateFlow(NOT_SYNCED)
    private val preferences = MutableStateFlow(UserPreferences.Default)

    private val details = detailsOf(summaryOf(title = "Clannad", alttitle = "CLANNAD"))

    private lateinit var detailsRepository: VnDetailsRepository
    private lateinit var downloadImage: DownloadImageUseCase
    private lateinit var shareImage: ShareImageUseCase

    @Before
    fun setUp() {
        declareMock<SessionRepository> { every { session } returns this@VnDetailsViewModelTest.session }
        declareMock<PreferencesRepository> { every { preferences } returns this@VnDetailsViewModelTest.preferences }
        declareMock<RemoteConfigRepository> {
            every { config } returns MutableStateFlow(RemoteConfig.Default.copy(detailsFreshSeconds = 7_200))
        }
        declareMock<CharacterRepository>()
        declareMock<ReleaseRepository>()
        declareMock<VnListRepository> {
            every { syncState } returns sync
            every { observeEntry(V17) } returns entry
            every { observeLabels() } returns listSource.flowOf(labels)
        }
        detailsRepository =
            declareMock {
                every { observeDetails(V17) } returns detailsSource.flowOf(database.filterNotNull().map { it.details })
                coEvery { refreshDetails(any(), any()) } just runs
            }
        downloadImage = declareMock { coEvery { this@declareMock.invoke(any(), any()) } just runs }
        shareImage = declareMock { coEvery { this@declareMock.invoke(any(), any()) } returns "content://image" }
    }

    @After
    fun tearDown() {
        // Their texts: coroutines may copy an exception that crosses a `withContext`.
        assertEquals("what is reported", expectedReports.map { "$it" }, errorReporter.captured.map { "$it" })
    }

    private fun viewModel(): VnDetailsViewModel = get { parametersOf(VnDetailsKey(V17)) }

    /** The ViewModel of Koin, with its state collected as the Route does it. */
    private fun TestScope.collectedViewModel(): VnDetailsViewModel {
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun refreshFailsWith(failure: Throwable) {
        coEvery { detailsRepository.refreshDetails(any(), any()) } throws failure
    }

    /** The next requests wait for the result. */
    private fun refreshStaysOpen(): CompletableDeferred<Unit> {
        val answer = CompletableDeferred<Unit>()
        coEvery { detailsRepository.refreshDetails(any(), any()) } coAnswers { answer.await() }
        return answer
    }

    private fun assertRequests(count: Int) {
        coVerify(exactly = count) { detailsRepository.refreshDetails(any(), any()) }
    }

    /** Each failure, its title and whether it is offline. */
    private val failures =
        listOf(
            Triple(NetworkException.Offline("POST /vn", IOException("down")), FormattingR.string.vnformatting_offline_title, true),
            Triple(NetworkException.RateLimited("POST /vn", null), FormattingR.string.vnformatting_rate_limited_title, false),
            Triple(NetworkException.Server("POST /vn", 500), FormattingR.string.vnformatting_server_title, false),
            Triple(IllegalStateException("boom"), FormattingR.string.vnformatting_unexpected_title, false),
        )

    /** `L8-I1`. */
    @Test
    fun theOpeningAndThePullRefresh() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()
            coVerify(exactly = 1) { detailsRepository.refreshDetails(V17, 7_200) }
            assertRequests(1)

            viewModel.onRefresh()
            coVerify(exactly = 1) { detailsRepository.refreshDetails(V17, 0) }
            assertRequests(2)
        }

    @Test
    fun aClearedCacheKeepsThePage() =
        runTest(UnconfinedTestDispatcher()) {
            database.value = Copy(details)
            val viewModel = viewModel()
            val collection = launch { viewModel.uiState.collect {} }
            val shown = viewModel.uiState.value
            assertEquals(PageStatus.Content, shown.status)

            database.value = Copy(null)
            assertEquals(shown, viewModel.uiState.value)

            // The flows stop after 5 seconds without a collector, then start again.
            collection.cancelAndJoin()
            advanceTimeBy(6_000)
            backgroundScope.launch { viewModel.uiState.collect {} }
            runCurrent()
            assertEquals(shown, viewModel.uiState.value)
        }

    @Test
    fun everyStatus() =
        runTest(UnconfinedTestDispatcher()) {
            fun VnDetailsViewModel.assertNothingShownBut(status: PageStatus) {
                assertEquals(status, uiState.value.status)
                assertTrue(uiState.value.images.isEmpty())
                assertNull(uiState.value.summary)
            }
            database.value = null
            val answer = refreshStaysOpen()
            val viewModel = collectedViewModel()
            viewModel.assertNothingShownBut(PageStatus.Loading)

            // A failure is known, but the database has not answered.
            answer.completeExceptionally(NetworkException.Server("POST /vn", 500))
            viewModel.assertNothingShownBut(PageStatus.Loading)
            database.value = Copy(null)
            viewModel.assertNothingShownBut(PageStatus.Failed)

            for ((failure, title, isOffline) in failures) {
                refreshFailsWith(failure)
                if (failure is IllegalStateException) expectedReports += failure
                viewModel.onRefresh()
                viewModel.assertNothingShownBut(PageStatus.Failed)
                val message = if (isOffline) FormattingR.string.vnformatting_vn_offline_message else FormattingR.string.vnformatting_vn_failed_message
                val expected = PageFailureUi(isOffline, UiText.Resource(title), UiText.Resource(message))
                assertEquals(expected, viewModel.uiState.value.failure)
            }

            refreshFailsWith(VnNotFoundException(V17))
            viewModel.onRefresh()
            viewModel.assertNothingShownBut(PageStatus.NotFound)
            assertNull(viewModel.uiState.value.failure)
            database.value = Copy(detailsOf(summaryOf(image = coverOf("cover"))))
            viewModel.assertNothingShownBut(PageStatus.NotFound)

            coEvery { detailsRepository.refreshDetails(any(), any()) } just runs
            viewModel.onRefresh()
            runCurrent()
            assertEquals(PageStatus.Content, viewModel.uiState.value.status)
            assertEquals(1, viewModel.uiState.value.images.size)
            assertNotNull(viewModel.uiState.value.summary)
        }

    /** `L8-I3`. */
    @Test
    fun aFailureKeepsTheCopy() =
        runTest(UnconfinedTestDispatcher()) {
            database.value = Copy(details)
            val viewModel = collectedViewModel()
            val summary = viewModel.uiState.value.summary

            for ((failure, title, isOffline) in failures) {
                refreshFailsWith(failure)
                if (failure is IllegalStateException) expectedReports += failure
                viewModel.onRefresh()
                advanceTimeBy(501)
                val state = viewModel.uiState.value
                assertEquals(PageStatus.Content, state.status)
                assertEquals(summary, state.summary)
                assertEquals(
                    PageFailureUi(
                        isOffline,
                        UiText.Resource(title),
                        UiText.Resource(FormattingR.string.vnformatting_outdated_message),
                    ),
                    state.failure,
                )
            }
        }

    /** `ARCH-STATE-25`: the page waits for the request, then shows the error. */
    @Test
    fun aFailedReadWithoutACopyIsAnError() =
        runTest(UnconfinedTestDispatcher()) {
            detailsSource.breakDown()
            val answer = refreshStaysOpen()
            val viewModel = collectedViewModel()
            expectedReports += detailsSource.failure
            assertEquals(PageStatus.Loading, viewModel.uiState.value.status)
            answer.complete(Unit)
            assertEquals(PageStatus.Failed, viewModel.uiState.value.status)
            assertNotNull(viewModel.uiState.value.failure)

            coEvery { detailsRepository.refreshDetails(any(), any()) } just runs
            viewModel.onRefresh()
            expectedReports += detailsSource.failure
            assertEquals("it fails again", PageStatus.Failed, viewModel.uiState.value.status)

            detailsSource.repair()
            database.value = Copy(details)
            viewModel.onRefresh()
            assertEquals(PageStatus.Content, viewModel.uiState.value.status)
            assertNull(viewModel.uiState.value.failure)
        }

    /** `ARCH-STATE-25`: the content stays under a banner, also when the app returns from the background. */
    @Test
    fun aFailedReadKeepsThePageUnderABanner() =
        runTest(UnconfinedTestDispatcher()) {
            database.value = Copy(details)
            val viewModel = viewModel()
            val collection = launch { viewModel.uiState.collect {} }
            val summary = checkNotNull(viewModel.uiState.value.summary)

            fun assertKept() {
                assertEquals(PageStatus.Content, viewModel.uiState.value.status)
                assertEquals(summary, viewModel.uiState.value.summary)
                assertEquals(
                    UiText.Resource(FormattingR.string.vnformatting_outdated_message),
                    viewModel.uiState.value.failure
                        ?.message,
                )
            }
            detailsSource.breakDown()
            expectedReports += detailsSource.failure
            assertKept()

            // The state stops after 5 seconds, and the flow of the database 5 seconds later.
            collection.cancelAndJoin()
            advanceTimeBy(11_000)
            backgroundScope.launch { viewModel.uiState.collect {} }
            runCurrent()
            expectedReports += detailsSource.failure
            assertKept()

            detailsSource.repair()
            viewModel.onRefresh()
            assertNull(viewModel.uiState.value.failure)
        }

    /** `ARCH-STATE-25`: the list of the user is not the page, which stays and says that something failed. */
    @Test
    fun aFailedReadOfTheListIsABannerAboveThePage() =
        runTest(UnconfinedTestDispatcher()) {
            listSource.breakDown()
            database.value = Copy(details)
            val viewModel = collectedViewModel()
            expectedReports += listSource.failure
            assertEquals(PageStatus.Content, viewModel.uiState.value.status)
            assertNotNull(viewModel.uiState.value.failure)
            assertNull(viewModel.uiState.value.panel)

            listSource.repair()
            viewModel.onRefresh()
            assertNull(viewModel.uiState.value.failure)
            assertNotNull(viewModel.uiState.value.panel)
        }

    /** `L8-I2`. */
    @Test
    fun aSecondRefreshIsIgnored() =
        runTest(UnconfinedTestDispatcher()) {
            val answer = refreshStaysOpen()
            val viewModel = collectedViewModel()
            repeat(3) { viewModel.onRefresh() }
            assertRequests(1)

            answer.complete(Unit)
            viewModel.onRefresh()
            assertRequests(2)
        }

    @Test
    fun theTwoIndicators() =
        runTest(UnconfinedTestDispatcher()) {
            fun VnDetailsViewModel.assertIndicators(
                isRefreshing: Boolean,
                isUpdating: Boolean,
            ) {
                assertEquals("isRefreshing", isRefreshing, uiState.value.isRefreshing)
                assertEquals("isUpdating", isUpdating, uiState.value.isUpdating)
            }
            val opening = refreshStaysOpen()
            val viewModel = collectedViewModel()
            assertEquals(PageStatus.Loading, viewModel.uiState.value.status)
            viewModel.assertIndicators(isRefreshing = false, isUpdating = false)

            // The copy is old: it is shown while the automatic refresh goes on.
            database.value = Copy(details)
            viewModel.assertIndicators(isRefreshing = false, isUpdating = true)
            opening.complete(Unit)
            viewModel.assertIndicators(isRefreshing = false, isUpdating = false)

            // An immediate answer keeps the indicator of the pull for 500 ms.
            coEvery { detailsRepository.refreshDetails(any(), any()) } just runs
            viewModel.onRefresh()
            viewModel.assertIndicators(isRefreshing = true, isUpdating = false)
            advanceTimeBy(501)
            viewModel.assertIndicators(isRefreshing = false, isUpdating = false)
        }

    @Test
    fun aRetryWithoutACopyHasNoIndicator() =
        runTest(UnconfinedTestDispatcher()) {
            refreshFailsWith(NetworkException.Server("POST /vn", 500))
            val viewModel = collectedViewModel()
            assertEquals(PageStatus.Failed, viewModel.uiState.value.status)

            val answer = refreshStaysOpen()
            viewModel.onRefresh()
            assertEquals(PageStatus.Loading, viewModel.uiState.value.status)
            assertNull(viewModel.uiState.value.failure)
            assertFalse(viewModel.uiState.value.isRefreshing)

            // As the Repository does it: the copy is stored, then the request returns.
            coEvery { detailsRepository.refreshDetails(any(), any()) } just runs
            answer.complete(Unit)
            database.value = Copy(details)
            val state = viewModel.uiState.value
            assertEquals(PageStatus.Content, state.status)
            assertFalse(state.isRefreshing)
            assertFalse(state.isUpdating)
        }

    @Test
    fun onlyAnUnexpectedFailureIsReported() =
        runTest(UnconfinedTestDispatcher()) {
            val failure = IllegalStateException("boom")
            refreshFailsWith(failure)
            val viewModel = collectedViewModel()
            assertEquals(
                UiText.Resource(FormattingR.string.vnformatting_unexpected_title),
                viewModel.uiState.value.failure
                    ?.title,
            )
            expectedReports += failure

            refreshFailsWith(kotlinx.coroutines.CancellationException("left"))
            viewModel.onRefresh()
            assertNull(viewModel.uiState.value.failure)
        }

    /** `L8-I8`. */
    @Test
    fun everyKindOfPanel() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()

            fun assertPanel(
                kind: EntryPanelKind,
                summary: Int,
            ) {
                assertEquals(
                    kind,
                    viewModel.uiState.value.panel
                        ?.kind,
                )
                assertEquals(
                    UiText.Resource(summary),
                    viewModel.uiState.value.panel
                        ?.summary,
                )
            }
            entry.value = VnListEntry(vote = null, notes = null, labels = emptyList())
            assertPanel(EntryPanelKind.NotLoggedIn, R.string.vndetails_panel_not_logged_in)

            for (connected in listOf(Session.Connected(ACCOUNT), Session.Expired(ACCOUNT))) {
                session.value = connected
                entry.value = null
                sync.value = NOT_SYNCED
                assertPanel(EntryPanelKind.NotDownloaded, R.string.vndetails_panel_not_downloaded)
                sync.value = SYNCED
                assertPanel(EntryPanelKind.NotListed, R.string.vndetails_panel_not_listed)
                entry.value = VnListEntry(vote = null, notes = null, labels = emptyList())
                assertPanel(EntryPanelKind.Listed, R.string.vndetails_panel_listed)
                // The first synchronisation gives the entries before it ends.
                sync.value = NOT_SYNCED
                assertPanel(EntryPanelKind.Listed, R.string.vndetails_panel_listed)
            }
        }

    @Test
    fun theEntryOfThePanel() =
        runTest(UnconfinedTestDispatcher()) {
            session.value = Session.Connected(ACCOUNT)
            sync.value = SYNCED
            labels.value =
                listOf(12 to "Favourites", 2 to "Finished", 10 to "Owned", 7 to "Voted").map { (id, name) ->
                    VnLabel(LabelId.of(id), isPrivate = false, label = name, count = 1)
                }
            entry.value = VnListEntry(vote = 87, notes = "A note", labels = listOf(0, 2, 5, 7, 12).map(LabelId::of))
            val viewModel = collectedViewModel()

            fun panel() = viewModel.uiState.value.panel!!
            val finished = LabelId.BuiltIn.Finished.toUi()
            assertEquals(finished.text, panel().summary)
            assertEquals("8.7", panel().vote?.text)
            assertTrue(panel().voteNumbers.none { it.isSelected })
            assertEquals((1..10).map { "$it" }, panel().voteNumbers.map { it.text })
            assertEquals(4, panel().statuses.size)
            assertEquals(listOf(finished), panel().statuses.filter { it.isSelected }.map { it.label })
            assertEquals(2, panel().wishlists.size)
            assertEquals(
                listOf(LabelId.BuiltIn.Wishlist.toUi()),
                panel().wishlists.filter { it.isSelected }.map { it.label },
            )
            assertEquals(
                listOf(EntryLabelUi(10, "Owned", isSelected = false), EntryLabelUi(12, "Favourites", isSelected = true)),
                panel().customLabels,
            )
            assertEquals("A note", panel().notes)

            entry.value = VnListEntry(vote = 80, notes = "  ", labels = listOf(LabelId.of(12)))
            assertEquals(listOf("8"), panel().voteNumbers.filter { it.isSelected }.map { it.text })
            assertEquals(UiText.Resource(R.string.vndetails_panel_listed), panel().summary)
            assertNull(panel().notes)
        }

    /** `L8-I6`. */
    @Test
    fun aChangeOfTheEntryMakesNoRequest() =
        runTest(UnconfinedTestDispatcher()) {
            database.value = Copy(detailsOf(details.summary.copy(image = coverOf("cover", sexual = 1.0))))
            session.value = Session.Connected(ACCOUNT)
            val viewModel = collectedViewModel()

            fun assertChanges(change: () -> Unit) {
                val before = viewModel.uiState.value
                change()
                assertNotEquals(before, viewModel.uiState.value)
            }
            assertChanges { entry.value = VnListEntry(vote = 50, notes = null, labels = emptyList()) }
            assertChanges { labels.value = listOf(VnLabel(LabelId.of(10), isPrivate = false, label = "Owned", count = 0)) }
            assertChanges {
                val language = preferences.value.titlesLanguage
                val other = TitlesLanguage.entries.first { it != language }
                preferences.value = preferences.value.copy(titlesLanguage = other)
            }
            assertChanges {
                val isHidden =
                    viewModel.uiState.value.images
                        .single()
                        .isHidden
                val level = if (isHidden) SexualLevel.Explicit else SexualLevel.Safe
                preferences.value = preferences.value.copy(sexualLevel = level)
            }
            assertRequests(1)
        }

    /** The parser of the ViewModel is the real one. */
    @Test
    fun theDescriptionIsParsed() =
        runTest(UnconfinedTestDispatcher()) {
            val summary = details.summary.copy(description = "[b]a[/b] [spoiler]secret[/spoiler]")
            database.value = Copy(details.copy(summary = summary))
            val viewModel = collectedViewModel()

            val bold = TextRunUi("a", persistentSetOf(TextStyleUi.Bold))
            val expected =
                FormattedTextUi(
                    persistentListOf(
                        TextPassageUi(persistentListOf(bold, TextRunUi(" "))),
                        TextPassageUi(persistentListOf(TextRunUi("secret")), isSpoiler = true),
                    ),
                )
            val shown = viewModel.uiState.value.summary
            assertEquals(expected, shown?.description)
        }

    /** `LP-I6`, `PREF-5`. */
    @Test
    fun theSpoilersStartShownAtSpoilMeOnly() =
        runTest(UnconfinedTestDispatcher()) {
            database.value = Copy(details)
            val viewModel = collectedViewModel()

            fun areShown() = viewModel.uiState.value.areSpoilersShown

            fun entryWith(label: LabelId) = VnListEntry(vote = null, notes = null, labels = listOf(label))
            for (level in SpoilerLevel.entries) {
                preferences.value = UserPreferences.Default.copy(spoilerLevel = level, spoilIfFinished = false)
                assertEquals("$level", level == SpoilerLevel.All, areShown())
            }

            preferences.value = UserPreferences.Default.copy(spoilerLevel = SpoilerLevel.Hide, spoilIfFinished = true)
            assertFalse(areShown())
            entry.value = entryWith(LabelId.BuiltIn.Playing)
            assertFalse(areShown())
            entry.value = entryWith(LabelId.BuiltIn.Finished)
            assertTrue(areShown())
            entry.value = entryWith(LabelId.BuiltIn.Playing)
            assertFalse(areShown())
            assertRequests(1)
        }

    @Test
    fun theImageIsSavedAndShared() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()

            viewModel.onSaveImage("https://image", "content://target")
            coVerify(exactly = 1) { downloadImage("https://image", "content://target") }
            assertEquals(GalleryMessageUiState.ImageSaved("content://target"), viewModel.uiState.value.message)
            viewModel.onMessageShown()
            assertNull(viewModel.uiState.value.message)

            viewModel.onOpenImageFailed()
            assertEquals(GalleryMessageUiState.OpenFailed, viewModel.uiState.value.message)
            viewModel.onMessageShown()

            viewModel.onShareImage("https://image", "v17-1.jpg")
            coVerify(exactly = 1) { shareImage("https://image", "v17-1.jpg") }
            assertEquals("content://image", viewModel.uiState.value.sharedImage)
            assertNull(viewModel.uiState.value.message)
            viewModel.onImageShared()
            assertNull(viewModel.uiState.value.sharedImage)

            val failure = NetworkException.Offline("image", IOException("down"))
            coEvery { downloadImage(any(), any()) } throws failure
            coEvery { shareImage(any(), any()) } throws failure
            viewModel.onSaveImage("https://image", "")
            assertEquals(GalleryMessageUiState.SaveFailed, viewModel.uiState.value.message)
            viewModel.onShareImage("https://image", "v17-1.jpg")
            assertEquals(GalleryMessageUiState.ShareFailed, viewModel.uiState.value.message)
            assertNull(viewModel.uiState.value.sharedImage)
        }
}
