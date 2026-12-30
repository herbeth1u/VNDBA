package org.vndba.core.uitesting

import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import androidx.test.platform.app.InstrumentationRegistry

/** Long enough for a cold emulator of the CI. It is a limit, not a measurement (`TEST-11`). */
const val TIMEOUT_MILLIS: Long = 30_000L

/** A title can have the same text as a button: only the button has a click action. */
fun button(text: String): SemanticsMatcher = hasText(text) and hasClickAction() and isEnabled()

/** The Back of the system, for the window that has the focus. */
fun pressBack() {
    InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
}

fun ComposeTestRule.openTab(label: String) = click(hasContentDescription(label) and hasClickAction())

@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.waitFor(matcher: SemanticsMatcher) = waitUntilExactlyOneExists(matcher, TIMEOUT_MILLIS)

/** A node of a lazy list can exist outside the visible part of the screen: [waitFor] alone does not see it. */
fun ComposeTestRule.waitForDisplayed(matcher: SemanticsMatcher) {
    waitFor(matcher)
    onNode(matcher).assertIsDisplayed()
}

fun ComposeTestRule.click(matcher: SemanticsMatcher) {
    waitFor(matcher)
    onNode(matcher).performClick()
}

/**
 * Sets the text without focusing the field, so the keyboard stays closed. `performTextInput` opens it: the screen then
 * shrinks while the test goes on, and the next tap can miss its button on a small screen.
 */
fun ComposeTestRule.enterText(
    matcher: SemanticsMatcher,
    text: String,
) {
    waitFor(matcher)
    onNode(matcher).performSemanticsAction(SemanticsActions.SetText) { setText -> setText(AnnotatedString(text)) }
}
