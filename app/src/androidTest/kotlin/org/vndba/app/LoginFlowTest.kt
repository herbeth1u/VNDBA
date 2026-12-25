package org.vndba.app

import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.vndba.core.network.NetworkException
import org.vndba.core.uitesting.MinSdkTest
import org.vndba.core.uitesting.button
import org.vndba.core.uitesting.click
import org.vndba.core.uitesting.openTab
import org.vndba.core.uitesting.waitFor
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

    @MinSdkTest
    @Test
    fun aLoginThenALogoutAreShownOnEveryScreen() {
        compose.waitFor(hasText("You are not logged in"))
        compose.click(button("Log in"))
        compose.waitFor(tokenField)
        compose.onNode(tokenField).performTextInput(TEST_TOKEN)
        compose.scrollAndClick(button("Log in"))
        compose.waitFor(hasText("Logged in as alice"))
        compose.openTab("Settings")
        compose.waitFor(hasText("VNDB account") and hasText("Logged in as alice"))

        compose.openTab("My VN list")
        compose.scrollAndClick(button("Log out"))
        compose.click(button("Log out") and hasAnyAncestor(isDialog()))
        compose.waitFor(hasText("Not logged in"))
        compose.openTab("Settings")
        compose.waitFor(hasText("VNDB account") and hasText("Not logged in"))
        compose.openTab("My VN list")
        compose.click(hasContentDescription("Navigate back"))
        compose.waitFor(hasText("You are not logged in"))
    }

    @Test
    fun aRejectedSessionIsShownOnEveryScreen() {
        runBlocking {
            session.repository.saveSession(TEST_TOKEN, Account("u1", "alice", Permissions(listRead = true, listWrite = true)))
        }
        assertThrows(NetworkException.Unauthorized::class.java) {
            runBlocking { session.repository.withToken { throw NetworkException.Unauthorized("GET /test") } }
        }

        compose.waitFor(button("Log in again"))
        compose.openTab("Settings")
        compose.click(hasText("Token rejected, log in again"))
        compose.waitFor(hasText("Token rejected"))
    }

    @Test
    fun theTypedTokenSurvivesARecreatedActivity() {
        compose.click(button("Log in"))
        compose.waitFor(tokenField)
        compose.onNode(tokenField).performTextInput(TEST_TOKEN)
        compose.click(hasContentDescription("Show the token"))
        compose.waitFor(hasContentDescription("Hide the token"))
        compose.onNode(tokenField).assertTextContains(TEST_TOKEN)

        compose.activityRule.scenario.recreate()

        compose.waitFor(tokenField)
        compose.onNode(tokenField).assertTextContains(TEST_TOKEN)
    }

    private val tokenField = hasSetTextAction()
}
