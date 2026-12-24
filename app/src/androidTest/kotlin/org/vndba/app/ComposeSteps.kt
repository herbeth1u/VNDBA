package org.vndba.app

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput

/** Long enough for a cold emulator of the CI. It is a limit, not a measurement (`TEST-11`). */
internal const val TIMEOUT_MILLIS: Long = 30_000L

/** "Log in" is a title and a button: only the button has a click action. */
internal fun button(text: String): SemanticsMatcher = hasText(text) and hasClickAction() and isEnabled()

internal fun AndroidComposeTestRule<*, MainActivity>.openTab(label: String) = click(hasContentDescription(label) and hasClickAction())

@OptIn(ExperimentalTestApi::class)
internal fun AndroidComposeTestRule<*, MainActivity>.waitFor(matcher: SemanticsMatcher) = waitUntilExactlyOneExists(matcher, TIMEOUT_MILLIS)

/** A node of a lazy list can exist outside the visible part of the screen: [waitFor] alone does not see it. */
internal fun AndroidComposeTestRule<*, MainActivity>.waitForDisplayed(matcher: SemanticsMatcher) {
    waitFor(matcher)
    onNode(matcher).assertIsDisplayed()
}

internal fun AndroidComposeTestRule<*, MainActivity>.click(matcher: SemanticsMatcher) {
    waitFor(matcher)
    onNode(matcher).performClick()
}

/**
 * For a button of the Login screen, which scrolls. It taps the left end: on a small screen the button "Open sample
 * detail" of the debug build covers the centre of a button at the bottom.
 */
internal fun AndroidComposeTestRule<*, MainActivity>.scrollAndClick(matcher: SemanticsMatcher) {
    waitFor(matcher)
    onNode(matcher).performScrollTo().performTouchInput { click(percentOffset(0.1f, 0.5f)) }
}
