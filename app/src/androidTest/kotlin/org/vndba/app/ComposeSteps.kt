package org.vndba.app

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import org.vndba.core.uitesting.waitFor

/**
 * For a button of the Login screen, which scrolls. It taps the left end: on a small screen the button "Open sample
 * detail" of the debug build covers the centre of a button at the bottom. The generic steps are in `:core:uitesting`.
 */
internal fun ComposeTestRule.scrollAndClick(matcher: SemanticsMatcher) {
    waitFor(matcher)
    onNode(matcher).performScrollTo().performTouchInput { click(percentOffset(0.1f, 0.5f)) }
}
