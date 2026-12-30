package org.vndba.app

import android.view.KeyEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasParent
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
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
import org.vndba.data.vnlist.model.SortDirection
import org.vndba.data.vnlist.model.VnListCriteria
import org.vndba.data.vnlist.model.VnListSort
import org.vndba.data.vnlist.model.VnListStatus

/** My VN list with its field and its panel, on the real graph, database and files, with [FakeVndb] as the network. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class VnListFlowTest {
    /** The orders are those of [PreferencesFlowTest]: everything is in place before the Activity starts. */
    @get:Rule(order = 0)
    internal val session = SessionTestRule()

    @get:Rule(order = 1)
    internal val preferences = PreferencesTestRule()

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
    fun theTextThenThePanelFilterTheList() {
        startWithASynchronisedList()
        compose.waitForDisplayed(hasText("Alpha 1"))

        // From the middle: the panel covers the bottom of the list.
        compose.onNode(list).performTouchInput { swipeUp(startY = centerY) }
        compose.onNode(field).assertIsNotDisplayed()
        compose.onNode(list).performTouchInput { swipe(center, center + Offset(0f, 120.dp.toPx()), durationMillis = 500) }
        compose.onNode(field).assertIsDisplayed()
        compose.onNode(hasText("Alpha 1")).assertIsNotDisplayed()

        compose.enterText(field, "beta")
        compose.waitFor(hasText("15 visual novels found"))

        swipeHeader(-200.dp)
        waitForPanel("Expanded")
        compose.scrollAndClick(chip("Finished"))
        compose.waitFor(hasText("8 visual novels found"))
        compose.waitFor(hasText("1 active filter"))

        scrollPanelDown()
        compose.onNode(panelContent).performTouchInput { swipeDown() }
        compose.waitForIdle()
        assertEquals(0f, panelScroll(), 0f)
        waitForPanel("Expanded")
        compose.onNode(panelContent).performTouchInput { swipeDown() }
        waitForPanel("Collapsed")

        compose.click(panelHeader)
        waitForPanel("Expanded")
        scrollPanelDown()
        swipeHeader(200.dp)
        waitForPanel("Collapsed")

        compose.click(panelHeader)
        waitForPanel("Expanded")
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        waitForPanel("Collapsed")
        assertFalse(compose.activity.isFinishing)
    }

    @MinSdkTest
    @Test
    fun theSortAndTheFiltersSurviveARestart() {
        startWithASynchronisedList()
        compose.click(panelHeader)
        waitForPanel("Expanded")

        compose.scrollAndClick(chip("Title"))
        compose.scrollAndClick(chip("Descending"))
        compose.scrollAndClick(chip("Finished"))
        waitForTheChoices()
        val expected =
            VnListCriteria(
                sort = VnListSort.TitleRomanized,
                direction = SortDirection.Descending,
                status = VnListStatus.Finished,
            )
        compose.waitUntil("the storage of the three choices", TIMEOUT_MILLIS) {
            runBlocking { listCriteria.repository.criteria.first() } == expected
        }

        simulateARestart()
        waitForTheChoices()

        runBlocking { preferences.repository.setResetFiltersAtStartup(true) }
        simulateARestart()
        compose.waitFor(hasText("30 visual novels found"))
        compose.onNode(hasText("active filter", substring = true)).assertDoesNotExist()
        waitForTheFirstCard("Beta 30")
    }

    @MinSdkTest
    @Test
    fun theKeyboardStaysClosedAtLaunch() {
        startWithASynchronisedList()
        assertTheKeyboardIsClosed()

        compose.activityRule.scenario.recreate()

        compose.waitFor(hasText("30 visual novels found"))
        assertTheKeyboardIsClosed()
    }

    @Test
    fun anExpiredSessionShowsItsBannerAboveTheList() {
        startWithASynchronisedList()
        FakeVndb.isTokenRejected = true

        compose.pull()

        compose.waitForDisplayed(hasText("Your token was rejected"))
        compose.waitForDisplayed(button("Log in again"))
        compose.waitForDisplayed(hasText("30 visual novels found"))
        compose.waitUntilDoesNotExist(refreshIndicator, TIMEOUT_MILLIS)

        compose.pull()
        compose.waitForIdle()
        compose.onNode(refreshIndicator).assertDoesNotExist()

        compose.click(button("Log in again"))
        compose.waitForDisplayed(hasSetTextAction() and hasText("VNDB token"))
    }

    private val list = hasScrollToIndexAction()

    private val field = hasSetTextAction()

    private val panelContent = hasScrollAction() and hasAnyDescendant(hasText("Sort by"))

    private fun chip(label: String): SemanticsMatcher = isSelectable() and hasText(label)

    /** "Alpha 1" is the first card with the default sort: it is Playing, and the entry that changed last. */
    private fun startWithASynchronisedList() {
        FakeVndb.entries =
            (1..30).map { id ->
                FakeVndb.Entry(
                    id = id,
                    lastmod = 1_700_000_000L - id,
                    title = if (id <= 15) "Alpha $id" else "Beta $id",
                    labels = listOf(if (id % 2 == 0) VnListStatus.Finished.label.id else VnListStatus.Playing.label.id),
                    vote = if (id in setOf(2, 4, 6)) 85 else null,
                )
            }
        runBlocking {
            session.repository.saveSession(TEST_TOKEN, Account("u1", "alice", Permissions(listRead = true, listWrite = true)))
        }
        waitForTheEndOfTheSynchronisation()
        compose.waitFor(hasText("30 visual novels found"))
    }

    private fun waitForPanel(position: String) {
        compose.waitFor(panelHeader and hasStateDescription(position))
        compose.waitForIdle()
    }

    private fun swipeHeader(distance: Dp) {
        compose.onNode(panelHeader).performTouchInput { swipe(center, center + Offset(0f, distance.toPx())) }
    }

    private fun scrollPanelDown() {
        compose.onNode(panelContent).performTouchInput { swipeUp() }
        compose.waitForIdle()
        assertTrue("The content of the panel did not scroll", panelScroll() > 0f)
    }

    private fun panelScroll(): Float =
        compose
            .onNode(panelContent)
            .fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange]
            .value()

    private fun waitForTheChoices() {
        compose.waitFor(hasText("15 visual novels found"))
        compose.waitFor(chip("Title") and isSelected())
        compose.waitFor(chip("Descending") and isSelected())
        compose.waitFor(chip("Finished") and isSelected())
        waitForTheFirstCard("Beta 30")
    }

    /** The highest card, and not only a card that exists: the list composes some that are out of sight. */
    private fun waitForTheFirstCard(title: String) {
        compose.waitUntil("the first card $title", TIMEOUT_MILLIS) {
            val cards = compose.onAllNodes(hasParent(list) and hasText(" ", substring = true)).fetchSemanticsNodes()
            val first = cards.minByOrNull { it.positionInRoot.y }
            first?.config?.get(SemanticsProperties.Text)?.any { it.text == title } == true
        }
    }

    /** A new Repository and new ViewModels on the same files, which is what a new process has. */
    private fun simulateARestart() {
        listCriteria.restartRepository()
        compose.runOnUiThread { compose.activity.viewModelStore.clear() }
        compose.activityRule.scenario.recreate()
    }

    private fun assertTheKeyboardIsClosed() {
        compose.onNode(field).assertIsNotFocused()
        val isKeyboardVisible =
            compose.runOnUiThread {
                val insets = checkNotNull(ViewCompat.getRootWindowInsets(compose.activity.window.decorView))
                insets.isVisible(WindowInsetsCompat.Type.ime())
            }
        assertFalse("The keyboard is open", isKeyboardVisible)
    }
}
