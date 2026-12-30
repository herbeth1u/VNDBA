package org.vndba.core.ui.panel

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.vndba.core.ui.R
import kotlin.math.roundToInt

/** Below this width of the panel, multiplied by the font scale, the summary goes under the title. */
private val STACKED_HEADER_WIDTH = 380.dp

/** The largest height of the content, as a part of the height of the pane. */
private const val PANEL_CONTENT_FRACTION = 0.6f

/** The speed, per second, from which a swipe in the content decides alone where the panel goes. */
private val PANEL_FLING_VELOCITY = 115.dp

private const val HALF_TURN_DEGREES = 180f

private val HeaderShape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)

internal enum class FloatingPanelValue { Expanded, Collapsed }

/** The position of a [FloatingPanel]: UI state only (`ARCH-STATE-2`). */
@Stable
class FloatingPanelState internal constructor(
    internal val draggable: AnchoredDraggableState<FloatingPanelValue>,
) {
    /** True as soon as the panel moves to its expanded position. */
    val isExpanded: Boolean
        get() = draggable.targetValue == FloatingPanelValue.Expanded

    /** The height of the header, measured, in pixels. 0 before the first layout. */
    var headerHeightPx: Int by mutableIntStateOf(0)
        internal set

    /** The distance between the panel and its expanded position, in pixels. 0 before the first layout. */
    internal val offsetPx: Float
        get() = draggable.offset.takeUnless { it.isNaN() } ?: 0f

    /** The part of the way to the collapsed position that is done: 0 when expanded, 1 when collapsed. */
    internal val collapsedFraction: Float
        get() {
            val collapsedPx = draggable.anchors.positionOf(FloatingPanelValue.Collapsed)
            return if (collapsedPx > 0f) (offsetPx / collapsedPx).coerceIn(0f, 1f) else 0f
        }

    /** [heightPx] is the height that the content leaves when the panel collapses: without the bottom inset. */
    internal fun onContentHeightChanged(heightPx: Int) {
        draggable.updateAnchors(
            newAnchors =
                DraggableAnchors {
                    FloatingPanelValue.Expanded at 0f
                    FloatingPanelValue.Collapsed at heightPx.toFloat()
                },
            // The default is the anchor nearest to the old offset: a content that grows would open a collapsed panel.
            newTarget = draggable.targetValue,
        )
    }

    internal suspend fun toggle() {
        draggable.animateTo(if (isExpanded) FloatingPanelValue.Collapsed else FloatingPanelValue.Expanded)
    }

    internal suspend fun collapse() {
        draggable.animateTo(FloatingPanelValue.Collapsed)
    }
}

/**
 * The position survives a recreated Activity and a change of destination. [initiallyExpanded] is for the previews: a
 * screen never gives it.
 */
@Composable
fun rememberFloatingPanelState(initiallyExpanded: Boolean = false): FloatingPanelState {
    var settled by rememberSaveable {
        mutableStateOf(if (initiallyExpanded) FloatingPanelValue.Expanded else FloatingPanelValue.Collapsed)
    }
    val state = remember { FloatingPanelState(AnchoredDraggableState(settled)) }
    LaunchedEffect(state) { snapshotFlow { state.draggable.settledValue }.collect { settled = it } }
    return state
}

/**
 * A panel that floats at the bottom of its parent, with a header that is always visible. [maxHeight] is the height that
 * the header and the content may use together, without [bottomInset]. The content scrolls behind [bottomInset] and ends
 * above it; under a collapsed panel, that area has the colour of the content. [summary] is the end of the header; its
 * parameter says that the header is stacked. The header gives its text colour through `LocalContentColor`, so [summary]
 * names no colour. [trailing] is drawn after it, at the end of the row, also when the header is stacked. Back collapses
 * the panel.
 */
@Suppress("LongParameterList") // The signature is the contract of lot L7.
@Composable
fun FloatingPanel(
    state: FloatingPanelState,
    title: String,
    maxHeight: Dp,
    bottomInset: Dp,
    summary: @Composable (isStacked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    // Inside the `if`, not with `enabled`: the last handler that is added acts first, and the shell has its own.
    if (state.isExpanded) BackHandler { scope.launch { state.collapse() } }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isStacked = maxWidth < STACKED_HEADER_WIDTH * LocalDensity.current.fontScale
        val maxContentHeight = this.maxHeight * PANEL_CONTENT_FRACTION
        Box(modifier = Modifier.clipToBounds()) {
            // The header is measured first, then the content gets at most the height that is left.
            Column(
                modifier =
                    Modifier
                        .heightIn(max = maxHeight.coerceAtLeast(0.dp) + bottomInset)
                        .offset { IntOffset(x = 0, y = state.offsetPx.roundToInt()) },
            ) {
                PanelHeader(state, title, isStacked, summary, trailing)
                Box(
                    modifier =
                        Modifier
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            // It takes the touches, so that a tap on the inset does not reach what the panel covers.
                            .pointerInput(Unit) { },
                ) {
                    PanelContent(state, bottomInset, Modifier.heightIn(max = maxContentHeight + bottomInset), content)
                }
            }
        }
    }
}

@Composable
private fun PanelHeader(
    state: FloatingPanelState,
    title: String,
    isStacked: Boolean,
    summary: @Composable (isStacked: Boolean) -> Unit,
    trailing: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val position = stringResource(if (state.isExpanded) R.string.ui_panel_expanded else R.string.ui_panel_collapsed)
    CompositionLocalProvider(LocalContentColor provides scheme.onPrimary) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .onSizeChanged { state.headerHeightPx = it.height }
                    .clip(HeaderShape)
                    .background(scheme.primary)
                    .anchoredDraggable(state.draggable, Orientation.Vertical)
                    .clickable(role = Role.Button) { scope.launch { state.toggle() } }
                    .semantics { stateDescription = position }
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PanelChevron(state.isExpanded)
            Spacer(Modifier.width(8.dp))
            if (isStacked) {
                Column(modifier = Modifier.weight(1f)) {
                    PanelTitle(title)
                    summary(true)
                }
            } else {
                PanelTitle(title, Modifier.weight(1f))
                summary(false)
            }
            trailing()
        }
    }
}

@Composable
private fun PanelTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        modifier = modifier,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.bodyLarge,
    )
}

/** Points down when the panel is expanded, and up when it is collapsed. */
@Composable
private fun PanelChevron(isExpanded: Boolean) {
    val rotation by animateFloatAsState(if (isExpanded) 0f else HALF_TURN_DEGREES, label = "panelChevron")
    Icon(
        painter = painterResource(R.drawable.ui_ic_expand_more),
        contentDescription = null,
        modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = rotation },
    )
}

@Composable
private fun PanelContent(
    state: FloatingPanelState,
    bottomInset: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    val flingPx = with(LocalDensity.current) { PANEL_FLING_VELOCITY.toPx() }
    val insetPx = with(LocalDensity.current) { bottomInset.roundToPx() }
    val connection = remember(state, flingPx) { PanelScrollConnection(state, flingPx) }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .onSizeChanged { state.onContentHeightChanged((it.height - insetPx).coerceAtLeast(0)) }
                // The header stops above the inset: the content goes on, so that none of it stays visible there.
                .offset { IntOffset(x = 0, y = (insetPx * state.collapsedFraction).roundToInt()) }
                .watchGestureStart(scroll, connection)
                .nestedScroll(connection)
                .verticalScroll(scroll)
                .padding(12.dp)
                .padding(bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

/** Tells [connection], before [scroll] moves, whether the content is at its top when the finger touches it. */
private fun Modifier.watchGestureStart(
    scroll: ScrollState,
    connection: PanelScrollConnection,
): Modifier =
    pointerInput(scroll, connection) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            connection.startedAtTop = scroll.value == 0
        }
    }

/**
 * Shares the finger between the scroll of the content and the panel: a swipe down moves the panel only when the content
 * was at its top at the start of the gesture.
 */
private class PanelScrollConnection(
    private val state: FloatingPanelState,
    private val flingPx: Float,
) : NestedScrollConnection {
    var startedAtTop: Boolean = false

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        val isGoingBack = source == NestedScrollSource.UserInput && available.y < 0 && state.offsetPx > 0
        return if (isGoingBack) dragBy(available.y) else Offset.Zero
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        val isCollapsing = source == NestedScrollSource.UserInput && available.y > 0 && startedAtTop
        return if (isCollapsing) dragBy(available.y) else Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (state.offsetPx <= 0) return Velocity.Zero
        val target =
            when {
                available.y > flingPx -> FloatingPanelValue.Collapsed
                available.y < -flingPx -> FloatingPanelValue.Expanded
                else -> state.draggable.targetValue
            }
        state.draggable.animateTo(target)
        return available
    }

    private fun dragBy(delta: Float): Offset = Offset(x = 0f, y = state.draggable.dispatchRawDelta(delta))
}
