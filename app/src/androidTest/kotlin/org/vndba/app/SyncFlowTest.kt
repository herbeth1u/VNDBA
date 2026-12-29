package org.vndba.app

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.vndba.core.uitesting.LaunchEffectsRule
import org.vndba.core.uitesting.MinSdkTest
import org.vndba.core.uitesting.TIMEOUT_MILLIS
import org.vndba.core.uitesting.button
import org.vndba.core.uitesting.click
import org.vndba.core.uitesting.enterText
import org.vndba.core.uitesting.waitFor
import org.vndba.core.uitesting.waitForDisplayed
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import org.vndba.data.vnlist.VnListRepository
import java.util.concurrent.CountDownLatch

/** The synchronisation as My VN list shows it, on the real graph and database with [FakeVndb] in place of the network. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SyncFlowTest {
    /** Order 0: the fake is in place before the Activity starts. */
    @get:Rule(order = 0)
    internal val session = SessionTestRule()

    /** Orders 2 and 3, for the same reasons as in [LoginFlowTest]. */
    @get:Rule(order = 2)
    internal val consent = ConsentTestRule()

    @get:Rule(order = 2)
    internal val listCriteria = ListCriteriaTestRule()

    @get:Rule(order = 3)
    val launchEffects = LaunchEffectsRule(MainActivity::class.java)

    @get:Rule(order = 4)
    val compose = createAndroidComposeRule<MainActivity>(ComposeUiTestConfig(effectContext = launchEffects.effectContext))

    @MinSdkTest
    @Test
    fun theListIsDownloadedAfterALogin() {
        FakeVndb.entries = entries(count = 250)
        compose.click(button("Log in"))
        compose.enterText(hasSetTextAction(), TEST_TOKEN)
        compose.scrollAndClick(button("Log in"))
        compose.waitFor(hasText("Logged in as alice"))

        compose.click(hasContentDescription("Navigate back"))

        compose.waitFor(hasText("250 visual novels found"))
    }

    @Test
    fun aPullRemovesADeletedEntry() {
        startWithASynchronisedList()
        FakeVndb.entries = FakeVndb.entries.filter { it.id != 125 }

        compose.pull()

        compose.waitFor(hasText("249 visual novels found"))
    }

    @Test
    fun aFailureIsShownUntilARetrySucceeds() {
        startWithASynchronisedList()
        FakeVndb.isOffline = true

        compose.pull()

        compose.waitForDisplayed(hasText("No connection"))
        compose.waitFor(hasText("250 visual novels found"))
        // "Retry" is ignored while the refresh of the pull still shows its indicator.
        compose.waitUntilDoesNotExist(refreshIndicator, TIMEOUT_MILLIS)
        FakeVndb.isOffline = false
        compose.click(button("Retry"))
        compose.waitUntilDoesNotExist(hasText("No connection"), TIMEOUT_MILLIS)
    }

    @Test
    fun aFailureDoesNotMoveAListThatIsScrolled() {
        FakeVndb.entries = entries(count = 250)
        FakeVndb.permissions = listOf("listwrite")
        saveSession(listRead = false)
        waitForTheEndOfTheSynchronisation()
        compose.waitForDisplayed(hasText("Limited access"))
        val gate = CountDownLatch(1)
        FakeVndb.gate = gate
        FakeVndb.isOffline = true
        compose.pull()
        compose.waitFor(refreshIndicator)
        // From the middle: the panel covers the bottom of the list.
        compose.onNode(list).performTouchInput { swipeUp(startY = centerY) }
        compose.onNode(hasText("Limited access")).assertIsNotDisplayed()

        gate.countDown()
        compose.waitUntilDoesNotExist(refreshIndicator, TIMEOUT_MILLIS)

        compose.onNode(hasText("No connection")).assertIsNotDisplayed()
        compose.onNode(hasText("250 visual novels found")).assertIsDisplayed()
        compose.onNode(list).performScrollToIndex(0)
        compose.waitForDisplayed(hasText("Limited access"))
        compose.waitForDisplayed(hasText("No connection"))
    }

    /** Nothing but a tap gives the focus to the field, so the keyboard stays closed. */
    @Test
    fun aRotationDoesNotFocusTheFilterField() {
        startWithASynchronisedList()
        compose.onNode(hasSetTextAction()).assertIsNotFocused()

        rotateToLandscape()

        compose.onNode(hasSetTextAction()).assertIsNotFocused()
    }

    /** The panel is at its largest height there, and the inset of the navigation bar is added to it. */
    @Test
    fun theExpandedPanelStaysBelowTheFieldInLandscape() {
        startWithASynchronisedList()
        rotateToLandscape()

        compose.click(panelHeader)
        compose.waitFor(panelHeader and hasStateDescription("Expanded"))
        compose.waitForIdle()

        val fieldBottom =
            compose
                .onNode(hasSetTextAction())
                .fetchSemanticsNode()
                .boundsInRoot.bottom
        val headerTop =
            compose
                .onNode(panelHeader)
                .fetchSemanticsNode()
                .boundsInRoot.top
        assertTrue("The header starts at $headerTop, the field ends at $fieldBottom", headerTop >= fieldBottom)
    }

    /**
     * The content passes behind the bar, its end stops above it, and a collapsed panel leaves nothing there. In
     * landscape, because the navigation bar of the app is under the panel in portrait.
     */
    @Test
    fun thePanelScrollsBehindTheNavigationBar() {
        startWithASynchronisedList()
        rotateToLandscape()
        val content = hasScrollAction() and hasAnyDescendant(hasText("Sort by"))
        val lastVote = hasText("10") and isSelectable()

        compose.click(panelHeader)
        compose.waitFor(panelHeader and hasStateDescription("Expanded"))
        compose.waitForIdle()

        val screenBottom =
            compose
                .onRoot()
                .fetchSemanticsNode()
                .size.height
                .toFloat()
        val barTop = screenBottom - navigationBarHeight()
        assertEquals(screenBottom, bottomOf(content), 1f)

        compose.onNode(content).performSemanticsAction(SemanticsActions.ScrollBy) { scrollBy -> scrollBy(0f, Float.MAX_VALUE) }
        compose.waitForIdle()
        compose.onNode(lastVote).assertIsDisplayed()
        assertTrue("The content ends at ${bottomOf(lastVote)}, the bar starts at $barTop", bottomOf(lastVote) <= barTop)

        compose.click(panelHeader)
        compose.waitFor(panelHeader and hasStateDescription("Collapsed"))
        compose.waitForIdle()
        compose.onNode(content).assertIsNotDisplayed()
        assertEquals(barTop, bottomOf(panelHeader), 1f)
    }

    /** The button is not tapped: the browser is outside the app. */
    @Test
    fun aTokenWithoutReadAccessShowsThePublicPart() {
        FakeVndb.entries = entries(count = 250, privateCount = 50)
        FakeVndb.permissions = listOf("listwrite")

        saveSession(listRead = false)

        compose.waitFor(hasText("200 visual novels found"))
        compose.waitForDisplayed(hasText("Limited access"))
        compose.waitForDisplayed(button("Manage tokens on VNDB"))
    }

    private val list = hasScrollToIndexAction()

    private val panelHeader = hasText("Advanced filters") and hasClickAction()

    private val refreshIndicator = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)

    private fun startWithASynchronisedList() {
        FakeVndb.entries = entries(count = 250)
        saveSession(listRead = true)
        waitForTheEndOfTheSynchronisation()
        compose.waitFor(hasText("250 visual novels found"))
    }

    private fun bottomOf(matcher: SemanticsMatcher): Float =
        compose
            .onNode(matcher)
            .fetchSemanticsNode()
            .boundsInRoot.bottom

    private fun navigationBarHeight(): Int =
        compose.runOnUiThread {
            val insets = checkNotNull(ViewCompat.getRootWindowInsets(compose.activity.window.decorView))
            insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
        }

    private fun rotateToLandscape() {
        compose.runOnUiThread { compose.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        compose.waitUntil(TIMEOUT_MILLIS) {
            compose.activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        }
        compose.waitFor(hasText("250 visual novels found"))
    }

    /** The fake can then change. The screen shows the time of the last synchronisation only with a failure. */
    private fun waitForTheEndOfTheSynchronisation() {
        val vnListRepository = GlobalContext.get().get<VnListRepository>()
        runBlocking {
            withTimeout(TIMEOUT_MILLIS) { vnListRepository.syncState.first { !it.isSyncing && it.lastSyncedAt != null } }
        }
    }

    private fun saveSession(listRead: Boolean) =
        runBlocking {
            session.repository.saveSession(TEST_TOKEN, Account("u1", "alice", Permissions(listRead = listRead, listWrite = true)))
        }

    /** The first [privateCount] entries are private. */
    private fun entries(
        count: Int,
        privateCount: Int = 0,
    ): List<FakeVndb.Entry> = (1..count).map { FakeVndb.Entry(id = it, lastmod = 1_700_000_000L + it, isPrivate = it <= privateCount) }
}
