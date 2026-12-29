package org.vndba.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import org.vndba.core.uitesting.waitFor

/**
 * For a button of a screen that scrolls. It taps the left end: on a small screen the button "Open sample
 * detail" of the debug build covers the centre of a button at the bottom. The generic steps are in `:core:uitesting`.
 */
internal fun ComposeTestRule.scrollAndClick(matcher: SemanticsMatcher) {
    waitFor(matcher)
    onNode(matcher).performScrollTo().performTouchInput { click(percentOffset(0.1f, 0.5f)) }
}

/**
 * Pulls My VN list down, from 48 dp below its filter field: the list also lies behind the field, which takes the
 * touches. The threshold of Material 3 is 80 dp, and the finger moves twice as far as the indicator.
 */
internal fun ComposeTestRule.pull() {
    val fieldBottom = onNode(hasSetTextAction()).fetchSemanticsNode().boundsInRoot.bottom
    onNode(hasScrollToIndexAction()).performTouchInput {
        val start = Offset(centerX, fieldBottom + 48.dp.toPx())
        swipe(start, start + Offset(0f, 240.dp.toPx()), durationMillis = 500)
    }
}
