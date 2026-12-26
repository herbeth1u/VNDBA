package org.vndba.app

import android.os.SystemClock
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.vndba.core.uitesting.LaunchEffectsRule
import org.vndba.core.uitesting.MinSdkTest
import org.vndba.core.uitesting.TIMEOUT_MILLIS
import org.vndba.core.uitesting.button
import org.vndba.core.uitesting.click
import org.vndba.core.uitesting.waitFor
import org.vndba.core.uitesting.waitForDisplayed
import org.vndba.data.preferences.model.Consent

private const val POLL_MILLIS = 50L

/** The first launch, on the real graph and the real file, with [FakePostHog] in place of the network. */
@MinSdkTest
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class WelcomeFlowTest {
    @get:Rule(order = 0)
    internal val session = SessionTestRule()

    @get:Rule(order = 2)
    internal val consent = ConsentTestRule(initial = Consent.Unknown)

    /** Order 3, for the same reason as in [LoginFlowTest]. */
    @get:Rule(order = 3)
    val launchEffects = LaunchEffectsRule(MainActivity::class.java)

    @get:Rule(order = 4)
    val compose = createAndroidComposeRule<MainActivity>(ComposeUiTestConfig(effectContext = launchEffects.effectContext))

    @Test
    fun acceptOpensTheAppAndStartsPostHog() {
        compose.waitForDisplayed(button("Decline"))
        compose.waitForDisplayed(button("Accept"))
        compose.onNode(hasContentDescription("My VN list") and hasClickAction()).assertDoesNotExist()
        assertEquals(emptyList<String>(), FakePostHog.requests)

        compose.click(button("Accept"))

        compose.waitFor(hasText("You are not logged in"))
        assertEquals(Consent.Granted, consent.stored())
        compose.waitUntil("the start of PostHog", TIMEOUT_MILLIS) { FakePostHog.configRequests == 1 }
    }

    @Test
    fun declineOpensTheAppAndSendsNothing() {
        compose.click(button("Decline"))
        compose.waitFor(hasText("You are not logged in"))
        assertEquals(Consent.Denied, consent.stored())

        compose.activityRule.scenario.recreate()

        compose.waitFor(hasText("You are not logged in"))
        compose.onNode(hasText("Welcome to VNDBA")).assertDoesNotExist()
        assertEquals(emptyList<String>(), FakePostHog.requests)
    }

    /** Depending on the Android version, Back destroys the Activity or only stops it. */
    @Test
    fun backLeavesTheAppWithoutAChoice() {
        val scenario = compose.activityRule.scenario
        compose.waitForDisplayed(button("Decline"))

        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

        // Not a wait of Compose: one that starts on an Activity that is then destroyed never ends.
        val left = setOf(Lifecycle.State.CREATED, Lifecycle.State.DESTROYED)
        val deadline = SystemClock.uptimeMillis() + TIMEOUT_MILLIS
        while (scenario.state !in left && SystemClock.uptimeMillis() < deadline) SystemClock.sleep(POLL_MILLIS)
        assertTrue("The Activity is ${scenario.state}", scenario.state in left)
        assertEquals(Consent.Unknown, consent.stored())
    }
}
