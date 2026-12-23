package org.vndba.app

import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.vndba.core.network.NetworkException
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions

/** The session across My VN list, Settings and Login, on the real graph with [FakeVndb] in place of the network. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class LoginFlowTest {
    /** Order 0: the fake is in place before the Activity starts. */
    @get:Rule(order = 0)
    internal val session = SessionTestRule()

    /**
     * Order 1. The splash stays until an effect of `AppRoute` collects the state of the app, and the launch waits for the
     * splash. The default dispatcher runs no effect before the launch returns, so the launch would never end.
     */
    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>(ComposeUiTestConfig(effectContext = UnconfinedTestDispatcher()))

    @Test
    fun aLoginThenALogoutAreShownOnEveryScreen() {
        waitFor(hasText("You are not logged in"))
        click(button("Log in"))
        waitFor(tokenField)
        compose.onNode(tokenField).performTextInput(TEST_TOKEN)
        scrollAndClick(button("Log in"))
        waitFor(hasText("Logged in as alice"))
        openTab("Settings")
        waitFor(hasText("VNDB account") and hasText("Logged in as alice"))

        openTab("My VN list")
        scrollAndClick(button("Log out"))
        click(button("Log out") and hasAnyAncestor(isDialog()))
        waitFor(hasText("Not logged in"))
        openTab("Settings")
        waitFor(hasText("VNDB account") and hasText("Not logged in"))
        openTab("My VN list")
        click(hasContentDescription("Navigate back"))
        waitFor(hasText("You are not logged in"))
    }

    @Test
    fun aRejectedSessionIsShownOnEveryScreen() {
        runBlocking {
            session.repository.saveSession(TEST_TOKEN, Account("u1", "alice", Permissions(listRead = true, listWrite = true)))
        }
        assertThrows(NetworkException.Unauthorized::class.java) {
            runBlocking { session.repository.withToken { throw NetworkException.Unauthorized("GET /test") } }
        }

        waitFor(button("Log in again"))
        openTab("Settings")
        click(hasText("Token rejected, log in again"))
        waitFor(hasText("Token rejected"))
    }

    @Test
    fun theTypedTokenSurvivesARecreatedActivity() {
        click(button("Log in"))
        waitFor(tokenField)
        compose.onNode(tokenField).performTextInput(TEST_TOKEN)
        click(hasContentDescription("Show the token"))
        waitFor(hasContentDescription("Hide the token"))
        compose.onNode(tokenField).assertTextContains(TEST_TOKEN)

        compose.activityRule.scenario.recreate()

        waitFor(tokenField)
        compose.onNode(tokenField).assertTextContains(TEST_TOKEN)
    }

    private val tokenField = hasSetTextAction()

    /** "Log in" is a title and a button: only the button has a click action. */
    private fun button(text: String): SemanticsMatcher = hasText(text) and hasClickAction() and isEnabled()

    private fun openTab(label: String) = click(hasContentDescription(label) and hasClickAction())

    private fun waitFor(matcher: SemanticsMatcher) = compose.waitUntilExactlyOneExists(matcher, TIMEOUT_MILLIS)

    private fun click(matcher: SemanticsMatcher) {
        waitFor(matcher)
        compose.onNode(matcher).performClick()
    }

    /**
     * For a button of the Login screen, which scrolls. It taps the left end: on a small screen the button "Open sample
     * detail" of the debug build covers the centre of a button at the bottom.
     */
    private fun scrollAndClick(matcher: SemanticsMatcher) {
        waitFor(matcher)
        compose.onNode(matcher).performScrollTo().performTouchInput { click(percentOffset(0.1f, 0.5f)) }
    }

    private companion object {
        /** Long enough for a cold emulator of the CI. It is a limit, not a measurement (`TEST-11`). */
        const val TIMEOUT_MILLIS = 30_000L
    }
}
