package org.vndba.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.vndba.core.uitesting.LaunchEffectsRule
import org.vndba.core.uitesting.MinSdkTest
import org.vndba.core.uitesting.TIMEOUT_MILLIS
import org.vndba.core.uitesting.button
import org.vndba.core.uitesting.click
import org.vndba.core.uitesting.openTab
import org.vndba.core.uitesting.pressBack
import org.vndba.core.uitesting.waitFor
import org.vndba.core.uitesting.waitForDisplayed
import org.vndba.data.preferences.model.Consent

private const val POLL_MILLIS = 50L
private const val ALPHA_LINK = "https://vndb.org/v17"

/**
 * The links to VNDB that another app opens (ARCH-NAV-15), on the real graph with [FakeVndb] as the network. The tests
 * that open a link cannot run below API 31, where no link reaches the app.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class DeepLinkFlowTest {
    /** The orders are those of [VnDetailsFlowTest]. */
    @get:Rule(order = 0)
    internal val session = SessionTestRule()

    @get:Rule(order = 1)
    internal val preferences = PreferencesTestRule()

    @get:Rule(order = 2)
    internal val consent = ConsentTestRule()

    @get:Rule(order = 3)
    val launchEffects = LaunchEffectsRule(MainActivity::class.java)

    /** Empty: each test starts the Activity itself, with the intent of a link or of the icon. */
    @get:Rule(order = 4)
    val compose = createEmptyComposeRule(ComposeUiTestConfig(effectContext = launchEffects.effectContext))

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private val context: Context = instrumentation.targetContext

    /** The title of the page. */
    private val alphaPage = hasText("Alpha") and !hasClickAction()

    @Before
    fun setUp() {
        FakeVndb.details = listOf(FakeVndb.Details(id = 17, title = "Alpha"))
    }

    /** No rule closes an Activity that a test starts itself. The next test must not find it. */
    @After
    fun closeTheApp() {
        instrumentation.runOnMainSync { activitiesIn(Stage.entries).forEach { it.finishAndRemoveTask() } }
        waitUntil("the end of every Activity") { activitiesIn(Stage.entries - Stage.DESTROYED).isEmpty() }
    }

    @Test
    fun aLinkStartsTheApp() {
        openLink("https://www.vndb.org/v17")
        compose.waitForDisplayed(alphaPage)

        leaveTheApp()
    }

    @Test
    fun aLinkLeavesTheRunningAppAsItWas() {
        val searchTab = hasContentDescription("Search") and isSelected()
        openFromTheIcon()
        compose.openTab("Search")
        compose.waitFor(searchTab)

        openLink(ALPHA_LINK)
        compose.waitForDisplayed(alphaPage)
        leaveTheApp()

        openFromTheIcon()
        compose.waitFor(searchTab)
        compose.onNode(alphaPage).assertDoesNotExist()
    }

    @Test
    fun upOnALinkOpensMyVnList() {
        openLink(ALPHA_LINK)
        compose.waitForDisplayed(alphaPage)

        compose.click(hasContentDescription("Navigate back") and hasClickAction())

        waitUntilResumed("My VN list") { it.intent.data == null }
        compose.waitFor(hasText("You are not logged in"))
        compose.onNode(alphaPage).assertDoesNotExist()
        leaveTheApp()
    }

    @Test
    fun aLinkWaitsForTheWelcomeAnswer() {
        runBlocking { consent.repository.setCrashReports(Consent.Unknown) }

        openLink(ALPHA_LINK)
        compose.waitFor(hasText("Welcome to VNDBA"))
        compose.onNode(alphaPage).assertDoesNotExist()

        compose.click(button("Decline"))
        compose.waitForDisplayed(alphaPage)
    }

    @Test
    fun aLinkIsOpenedOnce() {
        val first = openLink(ALPHA_LINK)
        compose.waitForDisplayed(alphaPage)
        compose.waitForIdle()

        instrumentation.runOnMainSync { first.recreate() }

        waitUntilResumed("the new Activity") { it !== first }
        compose.waitForDisplayed(alphaPage)
        // A link that was opened twice would need a second Back.
        leaveTheApp()
    }

    /** A lot that opens another address adds it here (ARCH-NAV-15). */
    @MinSdkTest
    @Test
    fun theAppClaimsThePagesOfVisualNovelsOnly() {
        val pages =
            listOf(
                "https://vndb.org/v1",
                "https://vndb.org/v17/",
                "https://vndb.org/v9999999?view=1#top",
                "http://vndb.org/v17",
                "https://www.vndb.org/v17",
            )
        val others =
            listOf("/v", "/v0", "/v017", "/v17.3", "/v17/chars", "/v/rand", "/v12345678", "/c17", "/u17", "/")
                .map { "https://vndb.org$it" } + "https://example.org/v17"

        val claimed = (pages + others).filter { isClaimed(it) }

        assertEquals(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) pages else emptyList(), claimed)
    }

    /** With the package of the app, so that Android 12 and later do not ask which app opens the link. */
    private fun linkIntent(link: String): Intent =
        Intent(Intent.ACTION_VIEW, link.toUri())
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .setPackage(context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun isClaimed(link: String): Boolean = context.packageManager.queryIntentActivities(linkIntent(link), PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()

    private fun openLink(link: String): Activity {
        context.startActivity(linkIntent(link))
        return waitUntilResumed("the page of $link") { it.intent.dataString == link }
    }

    private fun openFromTheIcon() {
        context.startActivity(checkNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName)))
        waitUntilResumed("the app") { it.intent.data == null }
    }

    /**
     * One Back, after which every Activity of the app is stopped or destroyed. "None is resumed" is not enough: that is
     * also true for a moment when Back shows another screen of the app, between the pause of one Activity and the resume
     * of the other.
     */
    private fun leaveTheApp() {
        compose.waitForIdle()
        pressBack()
        waitUntil("the app is left") { activitiesIn(Stage.entries - Stage.STOPPED - Stage.DESTROYED).isEmpty() }
    }

    /** With the focus too: the system gives Back to the window that has it. */
    private fun waitUntilResumed(
        description: String,
        isExpected: (Activity) -> Boolean,
    ): Activity {
        var resumed: Activity? = null
        waitUntil(description) {
            resumed = activitiesIn(listOf(Stage.RESUMED)).firstOrNull { isExpected(it) && it.hasWindowFocus() }
            resumed != null
        }
        return checkNotNull(resumed)
    }

    /** Not a wait of Compose: one that starts on an Activity that is then destroyed or stopped never ends. */
    private fun waitUntil(
        description: String,
        condition: () -> Boolean,
    ) {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT_MILLIS
        var isMet = false
        while (!isMet && SystemClock.uptimeMillis() < deadline) {
            instrumentation.runOnMainSync { isMet = condition() }
            if (!isMet) SystemClock.sleep(POLL_MILLIS)
        }
        assertTrue("Timed out: $description", isMet)
    }

    /** On the main thread only, as the registry asks. */
    private fun activitiesIn(stages: List<Stage>): List<Activity> = stages.flatMap { ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(it) }
}
