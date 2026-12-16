package org.vndba.domain.designsystem.scroller

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription

/**
 * What the scroller says to accessibility services (hypothesis H4 of lot L1): a range from 0 to 1 whose current value
 * is the position of the list, and a "set progress" action that moves the list, so that the scroller can be operated
 * without touch. It is a function of plain values so that a JVM test can check it with a recording receiver.
 *
 * [description] names the control. [position] is the position of the list from 0 to 1. [stateText] tells where the
 * list is (the label of the item at that position), or is null when there is none. [onPositionRequested] moves the
 * list to a position from 0 to 1; the value it receives is already clamped.
 */
internal fun SemanticsPropertyReceiver.fastScrollerSemantics(
    description: String,
    position: Float,
    stateText: String?,
    onPositionRequested: (Float) -> Unit,
) {
    contentDescription = description
    progressBarRangeInfo = ProgressBarRangeInfo(current = position.coerceIn(0f, 1f), range = 0f..1f)
    if (stateText != null) stateDescription = stateText
    setProgress { requested ->
        onPositionRequested(requested.coerceIn(0f, 1f))
        true
    }
}
