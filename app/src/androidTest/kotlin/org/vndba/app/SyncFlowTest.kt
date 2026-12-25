package org.vndba.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.vndba.core.uitesting.MinSdkTest
import org.vndba.core.uitesting.TIMEOUT_MILLIS
import org.vndba.core.uitesting.button
import org.vndba.core.uitesting.click
import org.vndba.core.uitesting.waitFor
import org.vndba.core.uitesting.waitForDisplayed
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import java.util.concurrent.CountDownLatch

/** The synchronisation as My VN list shows it, on the real graph and database with [FakeVndb] in place of the network. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class SyncFlowTest {
    /** Order 0: the fake is in place before the Activity starts. */
    @get:Rule(order = 0)
    internal val session = SessionTestRule()

    /** Order 1. The dispatcher is the one of [LoginFlowTest], for the same reason. */
    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>(ComposeUiTestConfig(effectContext = UnconfinedTestDispatcher()))

    @MinSdkTest
    @Test
    fun theListIsDownloadedAfterALogin() {
        FakeVndb.entries = entries(count = 250)
        compose.click(button("Log in"))
        compose.waitFor(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput(TEST_TOKEN)
        compose.scrollAndClick(button("Log in"))
        compose.waitFor(hasText("Logged in as alice"))

        compose.click(hasContentDescription("Navigate back"))

        compose.waitFor(hasText("250 visual novels"))
    }

    @Test
    fun aPullRemovesADeletedEntry() {
        startWithASynchronisedList()
        FakeVndb.entries = FakeVndb.entries.filter { it.id != 125 }

        pull()

        compose.waitFor(hasText("249 visual novels"))
    }

    @Test
    fun aFailureIsShownUntilARetrySucceeds() {
        startWithASynchronisedList()
        FakeVndb.isOffline = true

        pull()

        compose.waitForDisplayed(hasText("No connection"))
        compose.waitFor(hasText("250 visual novels"))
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
        compose.waitFor(hasText("Last synchronised", substring = true))
        compose.waitForDisplayed(hasText("Limited access"))
        val gate = CountDownLatch(1)
        FakeVndb.gate = gate
        FakeVndb.isOffline = true
        pull()
        compose.waitFor(refreshIndicator)
        compose.onNode(list).performTouchInput { swipeUp() }
        compose.onNode(hasText("Limited access")).assertIsNotDisplayed()

        gate.countDown()
        compose.waitUntilDoesNotExist(refreshIndicator, TIMEOUT_MILLIS)

        compose.onNode(hasText("No connection")).assertIsNotDisplayed()
        compose.onNode(hasText("250 visual novels")).assertIsDisplayed()
        compose.onNode(list).performScrollToIndex(0)
        compose.waitForDisplayed(hasText("Limited access"))
        compose.waitForDisplayed(hasText("No connection"))
    }

    /** The button is not tapped: the browser is outside the app. */
    @Test
    fun aTokenWithoutReadAccessShowsThePublicPart() {
        FakeVndb.entries = entries(count = 250, privateCount = 50)
        FakeVndb.permissions = listOf("listwrite")

        saveSession(listRead = false)

        compose.waitFor(hasText("200 visual novels"))
        compose.waitForDisplayed(hasText("Limited access"))
        compose.waitForDisplayed(button("Manage tokens on VNDB"))
    }

    private val list = hasScrollToIndexAction()

    private val refreshIndicator = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)

    /** "Last synchronised" says that the first synchronisation has ended: the fake can then change. */
    private fun startWithASynchronisedList() {
        FakeVndb.entries = entries(count = 250)
        saveSession(listRead = true)
        compose.waitFor(hasText("Last synchronised", substring = true))
        compose.waitFor(hasText("250 visual novels"))
    }

    private fun saveSession(listRead: Boolean) =
        runBlocking {
            session.repository.saveSession(TEST_TOKEN, Account("u1", "alice", Permissions(listRead = listRead, listWrite = true)))
        }

    /**
     * The threshold of Material 3 is 80 dp, and the finger moves twice as far as the indicator. The gesture is on the list:
     * on a small screen, a banner pushes the count out of sight.
     */
    private fun pull() {
        compose.onNode(list).performTouchInput {
            val start = topCenter + Offset(0f, 48.dp.toPx())
            swipe(start, start + Offset(0f, 240.dp.toPx()), durationMillis = 500)
        }
    }

    /** The first [privateCount] entries are private. */
    private fun entries(
        count: Int,
        privateCount: Int = 0,
    ): List<FakeVndb.Entry> = (1..count).map { FakeVndb.Entry(id = it, lastmod = 1_700_000_000L + it, isPrivate = it <= privateCount) }
}
