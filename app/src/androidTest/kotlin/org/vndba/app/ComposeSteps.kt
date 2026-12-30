package org.vndba.app

import android.view.KeyEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.koin.core.context.GlobalContext
import org.vndba.core.uitesting.TIMEOUT_MILLIS
import org.vndba.core.uitesting.waitFor
import org.vndba.data.vnlist.VnListRepository

/** The header of the panel of My VN list. It is also the node that holds the number of visual novels. */
internal val panelHeader: SemanticsMatcher = hasText("Advanced filters") and hasClickAction()

/** The indicator of a pull while the refresh runs. */
internal val refreshIndicator: SemanticsMatcher = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)

/** The Back of the system, for the window that has the focus. */
internal fun pressBack() {
    InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
}

/** For a node of a screen that scrolls. The generic steps are in `:core:uitesting`. */
internal fun ComposeTestRule.scrollAndClick(matcher: SemanticsMatcher) {
    waitFor(matcher)
    onNode(matcher).performScrollTo().performClick()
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

/** [FakeVndb] can then change. The screen shows the time of the last synchronisation only with a failure. */
internal fun waitForTheEndOfTheSynchronisation() {
    val vnListRepository = GlobalContext.get().get<VnListRepository>()
    runBlocking {
        withTimeout(TIMEOUT_MILLIS) { vnListRepository.syncState.first { !it.isSyncing && it.lastSyncedAt != null } }
    }
}
