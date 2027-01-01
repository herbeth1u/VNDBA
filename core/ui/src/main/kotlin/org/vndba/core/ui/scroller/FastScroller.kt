@file:Suppress("TooManyFunctions") // One public function per kind of list, and one function per part of the scroller.

package org.vndba.core.ui.scroller

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.vndba.core.ui.R
import kotlin.time.Duration.Companion.milliseconds

internal val ThumbTouchSize = 48.dp
private val ThumbLength = 40.dp
private val ThumbWidth = 6.dp
private val ThumbWidthDragged = 10.dp
private val ThumbEndPadding = 2.dp
internal val BubbleGap = 8.dp
private val HideDelay = 1_500.milliseconds

/**
 * A fast scroller: a thumb on the end edge of a vertical list that follows the list and can be dragged to jump through
 * it (`UI-5`). Put it in a `Box` on top of the `LazyColumn` that [state] drives, aligned to the end, inside the area
 * that is clear of the system bars (the screen handles its insets, `UI-1`); it fills the height it is given. The two
 * other functions are the same for the two vertical grids.
 *
 * - The thumb shows while the list scrolls or is dragged, stays 1.5 s after, then fades. It is not shown when the
 *   list fits on the screen. Only the thumb takes touches (and excludes the system back gesture there while shown),
 *   so the cards under the rest of the edge keep theirs.
 * - While the thumb is dragged, a bubble shows the label of the item at that position. [indexLabel] gives the label
 *   of an item index, or null for no bubble. It is called on every drag event, so it only looks up a text that is
 *   already prepared (O(1), hypothesis H3).
 * - Position and drag use the arithmetic of [ScrollPosition] (hypothesis H1); the list moves with `scrollToItem` on
 *   every drag event (hypothesis H2).
 * - Accessibility services see a range from 0 to 1 and a "set progress" action ([fastScrollerSemantics], hypothesis
 *   H4), also while the thumb is faded.
 *
 * The state here is UI state only (`ARCH-STATE-2`): the drag position, whether the thumb is shown and the size of the
 * track.
 */
@Composable
fun FastScroller(
    state: LazyListState,
    indexLabel: (Int) -> String?,
    modifier: Modifier = Modifier,
) {
    val target =
        remember(state) {
            ScrollTarget(state, state::scrollFraction, { state.layoutInfo.totalItemsCount }, { state.scrollToItem(it) })
        }
    FastScroller(target, indexLabel, modifier)
}

/** [FastScroller] for a `LazyVerticalGrid`. */
@Composable
fun FastScroller(
    state: LazyGridState,
    indexLabel: (Int) -> String?,
    modifier: Modifier = Modifier,
) {
    val target =
        remember(state) {
            ScrollTarget(state, state::scrollFraction, { state.layoutInfo.totalItemsCount }, { state.scrollToItem(it) })
        }
    FastScroller(target, indexLabel, modifier)
}

/** [FastScroller] for a `LazyVerticalStaggeredGrid`. */
@Composable
fun FastScroller(
    state: LazyStaggeredGridState,
    indexLabel: (Int) -> String?,
    modifier: Modifier = Modifier,
) {
    val target =
        remember(state) {
            ScrollTarget(state, state::scrollFraction, { state.layoutInfo.totalItemsCount }, { state.scrollToItem(it) })
        }
    FastScroller(target, indexLabel, modifier)
}

@Composable
private fun FastScroller(
    target: ScrollTarget,
    indexLabel: (Int) -> String?,
    modifier: Modifier = Modifier,
) {
    val thumbPx = with(LocalDensity.current) { ThumbTouchSize.roundToPx() }
    val scroller = remember(target, thumbPx) { ScrollerState(target, thumbPx) }
    val shown = rememberThumbShown(target, scroller.dragging)

    Box(
        modifier =
            modifier
                .fillMaxHeight()
                .width(ThumbTouchSize)
                .onSizeChanged { scroller.trackHeightPx = it.height },
    ) {
        val bubbleLabel by remember(scroller, indexLabel) {
            derivedStateOf { if (scroller.dragging) indexLabel(target.indexAt(scroller.position)) else null }
        }
        bubbleLabel?.let { label ->
            DragBubble(label = label, offsetY = scroller::thumbOffsetPx, modifier = Modifier.align(Alignment.TopEnd))
        }
        Thumb(
            scroller = scroller,
            indexLabel = indexLabel,
            shown = shown,
            modifier = Modifier.align(Alignment.TopEnd).offset { IntOffset(x = 0, y = scroller.thumbOffsetPx()) },
        )
    }
}

/** What a list and the two grids have in common: a position from 0 to 1, a number of items, and a jump to an item. */
@Stable
private class ScrollTarget(
    val state: ScrollableState,
    val fraction: () -> Float,
    private val itemCount: () -> Int,
    val scrollToItem: suspend (Int) -> Unit,
) {
    /** The index of the item at [position], from 0 to 1. */
    fun indexAt(position: Float): Int = ScrollPosition.indexAt(position, itemCount())
}

/**
 * The UI state of the scroller: whether the thumb is being dragged, where, and the height of the track. [thumbPx] is
 * the height of the touch area of the thumb.
 */
@Stable
private class ScrollerState(
    val target: ScrollTarget,
    private val thumbPx: Int,
) {
    var dragging by mutableStateOf(false)
    var dragFraction by mutableFloatStateOf(0f)
    var trackHeightPx by mutableIntStateOf(0)

    private val listFraction by derivedStateOf { target.fraction() }

    /** The position of the thumb from 0 to 1: under the finger while it is dragged, else where the list is. */
    val position: Float get() = if (dragging) dragFraction else listFraction

    /** The distance in pixels that the thumb travels between the two ends of the track. */
    private fun travelPx(): Int = (trackHeightPx - thumbPx).coerceAtLeast(0)

    fun thumbOffsetPx(): Int = (travelPx() * position).toInt()

    fun startDrag() {
        dragFraction = listFraction
        dragging = true
    }

    /** Moves the thumb by [deltaPx] pixels along the track, and the list to the item at the new position. */
    fun dragBy(
        deltaPx: Float,
        scope: CoroutineScope,
    ) {
        dragFraction = (dragFraction + deltaPx / travelPx().coerceAtLeast(1)).coerceIn(0f, 1f)
        scope.scrollToFraction(target, dragFraction)
    }
}

/**
 * Whether the thumb is shown: the list can scroll and is scrolling or dragged, or did so less than [HideDelay] ago. It
 * is shown at first, so that it hints at itself when a list appears.
 */
@Composable
private fun rememberThumbShown(
    target: ScrollTarget,
    dragging: Boolean,
): Boolean {
    val state = target.state
    var recentlyActive by remember { mutableStateOf(true) }
    val scrollable by remember(state) { derivedStateOf { state.canScrollForward || state.canScrollBackward } }
    val active = state.isScrollInProgress || dragging
    LaunchedEffect(active) {
        if (active) {
            recentlyActive = true
        } else {
            delay(HideDelay)
            recentlyActive = false
        }
    }
    return scrollable && (active || recentlyActive)
}

@Composable
private fun Thumb(
    scroller: ScrollerState,
    indexLabel: (Int) -> String?,
    shown: Boolean,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val description = stringResource(R.string.ui_scroll_position)
    val alpha by animateFloatAsState(targetValue = if (shown) 1f else 0f, label = "fastScrollerAlpha")
    Box(
        modifier =
            modifier
                .size(ThumbTouchSize)
                .then(if (shown) Modifier.systemGestureExclusion() else Modifier)
                .semantics {
                    fastScrollerSemantics(
                        description = description,
                        position = scroller.position,
                        stateText = indexLabel(scroller.target.indexAt(scroller.position)),
                        onPositionRequested = { requested -> scope.scrollToFraction(scroller.target, requested) },
                    )
                }.thumbDrag(shown, scroller, scope),
        contentAlignment = Alignment.CenterEnd,
    ) {
        ThumbPill(dragging = scroller.dragging, alpha = { alpha })
    }
}

/**
 * What is drawn of the thumb: a pill on the end edge, wider while it is dragged. The fade is drawn ([alpha], read when
 * drawing) and is not a layer alpha: Compose hides a node whose layer is fully transparent from accessibility
 * services, and the scroller must stay operable without touch while the thumb is faded (measured on the emulator).
 */
@Composable
internal fun ThumbPill(
    dragging: Boolean,
    alpha: () -> Float = { 1f },
) {
    val color = MaterialTheme.colorScheme.primary
    Box(
        modifier =
            Modifier
                .padding(end = ThumbEndPadding)
                .width(if (dragging) ThumbWidthDragged else ThumbWidth)
                .height(ThumbLength)
                .drawBehind {
                    drawRoundRect(
                        color = color,
                        cornerRadius = CornerRadius(size.width / 2),
                        alpha = alpha(),
                    )
                },
    )
}

/** Moves the list to the item at [fraction] (from 0 to 1) with `scrollToItem`, which also stops a fling. */
private fun CoroutineScope.scrollToFraction(
    target: ScrollTarget,
    fraction: Float,
) {
    val index = target.indexAt(fraction)
    launch { target.scrollToItem(index) }
}

/**
 * Drags the thumb: the position follows the finger by the distance it moves (so the thumb never jumps under it) and
 * the list moves to the item at that position on every event. Nothing is detected while the thumb is not [shown], so
 * a faded thumb takes no touch.
 */
private fun Modifier.thumbDrag(
    shown: Boolean,
    scroller: ScrollerState,
    scope: CoroutineScope,
): Modifier =
    pointerInput(shown) {
        if (!shown) return@pointerInput
        detectVerticalDragGestures(
            onDragStart = { scroller.startDrag() },
            onDragEnd = { scroller.dragging = false },
            onDragCancel = { scroller.dragging = false },
        ) { change, dragAmount ->
            change.consume()
            scroller.dragBy(dragAmount, scope)
        }
    }

/** The label of the item at the position of the thumb, to the start of the thumb, while it is dragged. */
@Composable
private fun DragBubble(
    label: String,
    offsetY: () -> Int,
    modifier: Modifier = Modifier,
) {
    val gapPx = with(LocalDensity.current) { (ThumbTouchSize + BubbleGap).roundToPx() }
    Box(
        modifier =
            modifier
                .offset { IntOffset(x = -gapPx, y = offsetY()) }
                .wrapContentWidth(align = Alignment.End, unbounded = true),
    ) {
        IndexBubble(label = label)
    }
}

@Composable
internal fun IndexBubble(label: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        tonalElevation = 3.dp,
        shadowElevation = 3.dp,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}
