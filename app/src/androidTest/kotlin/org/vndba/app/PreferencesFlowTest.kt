package org.vndba.app

import android.os.Build
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.vndba.core.uitesting.LaunchEffectsRule
import org.vndba.core.uitesting.MinSdkTest
import org.vndba.core.uitesting.TIMEOUT_MILLIS
import org.vndba.core.uitesting.button
import org.vndba.core.uitesting.click
import org.vndba.core.uitesting.openTab
import org.vndba.core.uitesting.waitFor
import org.vndba.data.preferences.model.Consent
import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.ViolenceLevel
import java.io.File

/** The Preferences screen and the theme of the app, on the real graph and the real file. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class PreferencesFlowTest {
    /** Orders 0 and 1: no session and the default preferences before the Activity starts. */
    @get:Rule(order = 0)
    internal val session = SessionTestRule()

    @get:Rule(order = 1)
    internal val preferences = PreferencesTestRule()

    /** Orders 2 and 3, for the same reasons as in [LoginFlowTest]. */
    @get:Rule(order = 2)
    internal val consent = ConsentTestRule()

    @get:Rule(order = 3)
    val launchEffects = LaunchEffectsRule(MainActivity::class.java)

    @get:Rule(order = 4)
    val compose = createAndroidComposeRule<MainActivity>(ComposeUiTestConfig(effectContext = launchEffects.effectContext))

    @MinSdkTest
    @Test
    fun everyChoiceSurvivesARecreatedActivity() {
        val hasDynamicColors = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        openPreferences()

        compose.scrollAndClick(segment("Dark"))
        waitForTheNightMode(isDark = true)
        compose.waitFor(segment("Dark") and isSelected())
        if (hasDynamicColors) compose.scrollAndClick(switch("Dynamic colours") and isOn())
        compose.scrollAndClick(segment("Original"))
        moveSlider("Default spoiler level", stop = 2)
        compose.scrollAndClick(switch("Spoil me if finished"))
        moveSlider("Sexual content", stop = 2)
        moveSlider("Violent content", stop = 2)
        compose.scrollAndClick(switch("Reset filters at startup"))
        waitForTheLastValues(hasDynamicColors)

        compose.activityRule.scenario.recreate()

        waitForTheLastValues(hasDynamicColors)
        val expected =
            UserPreferences(
                themeMode = ThemeMode.Dark,
                dynamicColors = !hasDynamicColors,
                titlesLanguage = TitlesLanguage.Original,
                spoilerLevel = SpoilerLevel.All,
                spoilIfFinished = true,
                sexualLevel = SexualLevel.Explicit,
                violenceLevel = ViolenceLevel.Brutal,
                defaultReleaseLanguages = emptySet(),
                defaultReleasePlatforms = emptySet(),
                resetFiltersAtStartup = true,
                crashReports = Consent.Denied,
            )
        assertEquals(expected, runBlocking { preferences.repository.preferences.first() })
    }

    @MinSdkTest
    @Test
    fun theDarkThemeApplies() {
        openPreferences()

        compose.scrollAndClick(segment("Dark"))
        waitForTheTheme(label = "Dark", isDark = true) { it < 0.2f }

        compose.scrollAndClick(segment("Light"))
        waitForTheTheme(label = "Light", isDark = false) { it > 0.8f }
    }

    @Test
    fun theSlidersWorkThroughAccessibility() {
        openPreferences()
        val sliders =
            mapOf(
                "Default spoiler level" to listOf("Hide", "Minor", "Spoil me!"),
                "Sexual content" to listOf("Safe", "Suggestive", "Explicit"),
                "Violent content" to listOf("Safe", "Violent", "Brutal"),
            )
        sliders.forEach { (title, labels) ->
            listOf(1, 2, 0).forEach { stop ->
                moveSlider(title, stop)
                compose.waitFor(slider(title, labels[stop]))
            }
        }
    }

    /** The file stands for a report that waits: a debug build takes none, and the stop must delete the folder. */
    @MinSdkTest
    @Test
    fun theSwitchStartsAndStopsPostHog() {
        val crashReports = switch("Send crash reports")
        val queue = File(InstrumentationRegistry.getInstrumentation().targetContext.noBackupFilesDir, "ph-queue")
        openPreferences()
        compose.waitFor(crashReports and isOff())

        compose.scrollAndClick(crashReports)
        compose.waitFor(crashReports and isOn())
        assertEquals(Consent.Granted, consent.stored())
        compose.waitUntil("the start of PostHog", TIMEOUT_MILLIS) { FakePostHog.configRequests == 1 }
        queue.mkdirs()
        File(queue, "waiting.event").writeText("{}")

        compose.scrollAndClick(crashReports)
        compose.waitFor(crashReports and isOff())
        assertEquals(Consent.Denied, consent.stored())
        compose.waitUntil("the deletion of the queue", TIMEOUT_MILLIS) { !queue.exists() }
    }

    /** Before API 31, the system has no page about the links of an app. */
    @MinSdkTest
    @Test
    fun theRowOfTheLinksIsShownFromAndroid12() {
        val row = button("Open VNDB links in the app")
        openPreferences()
        // The section after the one of the links.
        compose.waitFor(switch("Send crash reports"))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            compose.onNode(row).assertExists()
        } else {
            compose.onNode(row).assertDoesNotExist()
        }
    }

    private fun openPreferences() {
        compose.openTab("Settings")
        compose.click(button("Preferences"))
        compose.waitFor(segment("System") and isSelected())
    }

    private fun waitForTheLastValues(hasDynamicColors: Boolean) {
        compose.waitFor(segment("Dark") and isSelected())
        if (hasDynamicColors) {
            compose.waitFor(switch("Dynamic colours") and isOff())
        } else {
            compose.onNode(switch("Dynamic colours")).assertDoesNotExist()
        }
        compose.waitFor(segment("Original") and isSelected())
        compose.waitFor(slider("Default spoiler level", "Spoil me!"))
        compose.waitFor(switch("Spoil me if finished") and isOn())
        compose.waitFor(slider("Sexual content", "Explicit"))
        compose.waitFor(slider("Violent content", "Brutal"))
        compose.waitFor(switch("Reset filters at startup") and isOn())
    }

    /**
     * From API 31 the system recreates the Activity after a change of theme. This comes before any other wait: a wait of
     * Compose that starts on the former Activity never ends once this one is destroyed, not even at its timeout.
     */
    private fun waitForTheNightMode(isDark: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            compose.waitUntil("the night mode of the system, dark = $isDark", TIMEOUT_MILLIS) {
                compose.activity.resources.configuration.isNightModeActive == isDark
            }
        }
    }

    private fun waitForTheTheme(
        label: String,
        isDark: Boolean,
        isExpectedLuminance: (Float) -> Boolean,
    ) {
        waitForTheNightMode(isDark)
        compose.waitFor(segment(label) and isSelected())
        compose.waitUntil("the icons of the system bars for $label", TIMEOUT_MILLIS) { haveBarsLightAppearance() == !isDark }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            assertFalse(compose.runOnIdle { compose.activity.window.isNavigationBarContrastEnforced })
        }
        compose.waitUntil("the background for $label", TIMEOUT_MILLIS) { isExpectedLuminance(backgroundLuminance()) }
    }

    /** Null while the two bars differ. */
    private fun haveBarsLightAppearance(): Boolean? =
        compose.runOnIdle {
            val window = compose.activity.window
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.isAppearanceLightStatusBars.takeIf { it == controller.isAppearanceLightNavigationBars }
        }

    /** Beside the top bar: lower, the row of a switch that is on fills the width with its own colour. */
    private fun backgroundLuminance(): Float {
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        return pixels[2, pixels.height / 8].luminance()
    }

    private fun moveSlider(
        title: String,
        stop: Int,
    ) {
        compose.waitFor(hasContentDescription(title))
        compose.onNode(hasContentDescription(title)).performSemanticsAction(SemanticsActions.SetProgress) { it(stop.toFloat()) }
    }

    private fun segment(label: String): SemanticsMatcher = isSelectable() and hasText(label)

    private fun switch(title: String): SemanticsMatcher = isToggleable() and hasText(title)

    private fun slider(
        title: String,
        label: String,
    ): SemanticsMatcher = hasContentDescription(title) and hasStateDescription(label)
}
