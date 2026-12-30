package org.vndba.core.ui.zoom

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

private const val MIN_SCALE = 1f
private const val MIDDLE_SCALE = 2.5f
private const val MAX_SCALE = 5f

/** Two scales closer than this are the same step of the double tap. */
private const val SCALE_TOLERANCE = 0.01f

private const val DOUBLE_TAP_MS = 250

/** The pixels that a change of the scale counts for, against the touch slop. */
private const val ZOOM_SLOP_PX = 200f

/** A finger that has not moved for this time before it is lifted has no velocity. */
private const val STOPPED_FINGER_MS = 40L

/** The zoom and the place of one image inside its container: UI state only (`ARCH-STATE-2`). */
@Stable
class ZoomState internal constructor() {
    private var container by mutableStateOf(Size.Zero)
    private var ratio by mutableFloatStateOf(1f)

    /** From 1 to 5. */
    var scale: Float by mutableFloatStateOf(MIN_SCALE)
        private set

    /** The distance between the centre of the image and the centre of the container, in pixels. */
    var offset: Offset by mutableStateOf(Offset.Zero)
        private set

    val isZoomed: Boolean
        get() = scale > MIN_SCALE

    /** The width of the image divided by its height. The caller sets it. */
    var aspectRatio: Float
        get() = ratio
        set(value) {
            ratio = value
            // Not observed: a composition that sets the ratio must not run again at each step of a gesture.
            Snapshot.withoutReadObservation { keepInBounds() }
        }

    internal fun onContainerChanged(size: Size) {
        container = size
        keepInBounds()
    }

    /**
     * Multiplies the scale by [zoom], the point of the image under [centroid] staying under it, then moves the image by
     * [pan]. [centroid] is a position in the container.
     */
    internal fun transform(
        centroid: Offset,
        pan: Offset,
        zoom: Float,
    ) {
        scaleTo(centroid, scale * zoom, pan)
    }

    /** The scale that a double tap gives: the next step, and the first one after the last. */
    internal fun nextScale(): Float =
        when {
            scale < MIDDLE_SCALE - SCALE_TOLERANCE -> MIDDLE_SCALE
            scale < MAX_SCALE - SCALE_TOLERANCE -> MAX_SCALE
            else -> MIN_SCALE
        }

    internal suspend fun animateToNextScale(centroid: Offset) {
        Animatable(scale).animateTo(nextScale(), tween(DOUBLE_TAP_MS)) { scaleTo(centroid, value) }
    }

    /** Lets the image go on at [velocity], each axis until it stops or reaches its bound. */
    internal fun fling(
        scope: CoroutineScope,
        velocity: Velocity,
        decay: DecayAnimationSpec<Float>,
    ): Job =
        scope.launch {
            val bound = bounds()
            launch { decayFrom(offset.x, bound.x, velocity.x, decay) { offset = inBounds(offset.copy(x = it)) } }
            launch { decayFrom(offset.y, bound.y, velocity.y, decay) { offset = inBounds(offset.copy(y = it)) } }
        }

    private fun scaleTo(
        centroid: Offset,
        target: Float,
        pan: Offset = Offset.Zero,
    ) {
        val newScale = target.coerceIn(MIN_SCALE, MAX_SCALE)
        val fromCentre = centroid - container.center
        val newOffset = fromCentre - (fromCentre - offset) * (newScale / scale) + pan
        scale = newScale
        offset = inBounds(newOffset)
    }

    private fun keepInBounds() {
        transform(centroid = container.center, pan = Offset.Zero, zoom = 1f)
    }

    private fun inBounds(wanted: Offset): Offset {
        val bound = bounds()
        return Offset(wanted.x.coerceIn(-bound.x, bound.x), wanted.y.coerceIn(-bound.y, bound.y))
    }

    /** The largest offset on each axis. 0 on an axis where the image is smaller than the container. */
    private fun bounds(): Offset {
        val content = fittedSize()
        return Offset(
            x = max(0f, (content.width * scale - container.width) / 2f),
            y = max(0f, (content.height * scale - container.height) / 2f),
        )
    }

    /** The size of the image at the scale 1. */
    private fun fittedSize(): Size =
        when {
            container.minDimension <= 0f || ratio <= 0f -> Size.Zero
            container.width / container.height > ratio -> Size(container.height * ratio, container.height)
            else -> Size(container.width, container.width / ratio)
        }
}

private suspend fun decayFrom(
    start: Float,
    bound: Float,
    velocity: Float,
    decay: DecayAnimationSpec<Float>,
    onMove: (Float) -> Unit,
) {
    if (bound <= 0f) return
    val position = Animatable(start)
    position.updateBounds(-bound, bound)
    position.animateDecay(velocity, decay) { onMove(value) }
}

@Composable
fun rememberZoomState(): ZoomState = remember { ZoomState() }

/** The gestures, for the container of the image. [onTap] is called for a tap that is not the start of a double tap. */
@Composable
fun Modifier.zoomGestures(
    state: ZoomState,
    onTap: () -> Unit,
): Modifier {
    val scope = rememberCoroutineScope()
    val decay = rememberSplineBasedDecay<Float>()
    val currentOnTap by rememberUpdatedState(onTap)
    val motion = remember(state, scope, decay) { ZoomMotion(state, scope, decay) }
    return onSizeChanged { state.onContainerChanged(it.toSize()) }
        .pointerInput(motion) {
            detectTapGestures(
                onDoubleTap = { motion.zoomToNextScale(it) },
                onTap = { currentOnTap() },
            )
        }
        // After the taps, so that it sees each event first: a drag that it consumes is not a tap.
        .pointerInput(motion) { detectZoomGestures(state, motion) }
}

/** The scale and the offset, for the image itself. They are read in the draw phase. */
fun Modifier.zoomed(state: ZoomState): Modifier =
    graphicsLayer {
        scaleX = state.scale
        scaleY = state.scale
        translationX = state.offset.x
        translationY = state.offset.y
    }

/** The two movements that go on without a finger. */
private class ZoomMotion(
    private val state: ZoomState,
    private val scope: CoroutineScope,
    private val decay: DecayAnimationSpec<Float>,
) {
    private var fling: Job? = null
    private var doubleTap: Job? = null

    fun zoomToNextScale(centroid: Offset) {
        stop()
        doubleTap = scope.launch { state.animateToNextScale(centroid) }
    }

    fun fling(velocity: Velocity) {
        stop()
        fling = state.fling(scope, velocity, decay)
    }

    /** For a new touch. The animation of a double tap goes on: the touch can be the start of the next double tap. */
    fun stopFling() {
        fling?.cancel()
    }

    fun stop() {
        fling?.cancel()
        doubleTap?.cancel()
    }
}

/**
 * Moves and zooms the image. It consumes nothing before the touch slop, nor for one finger on an image that is not
 * zoomed, so that a pager around it keeps its swipe.
 */
private suspend fun PointerInputScope.detectZoomGestures(
    state: ZoomState,
    motion: ZoomMotion,
) {
    awaitEachGesture {
        val drag = ZoomDrag(viewConfiguration.touchSlop)
        awaitFirstDown(requireUnconsumed = false)
        motion.stopFling()
        var isOurs: Boolean
        do {
            val event = awaitPointerEvent()
            isOurs = event.changes.none { it.isConsumed }
            val movesTheImage = state.isZoomed || event.changes.count { it.pressed } > 1
            if (isOurs && movesTheImage && drag.add(event)) {
                motion.stop()
                state.transform(event.calculateCentroid(), event.calculatePan(), event.calculateZoom())
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        } while (isOurs && event.changes.any { it.pressed })
        if (isOurs && drag.isPastSlop && state.isZoomed) {
            motion.fling(drag.velocity(currentEvent, viewConfiguration.maximumFlingVelocity))
        }
    }
}

/** What one gesture has done since its first finger. */
private class ZoomDrag(
    private val touchSlop: Float,
) {
    private val tracker = VelocityTracker()
    private var pan = Offset.Zero
    private var zoom = 1f
    private var lastMoveMillis = 0L

    var isPastSlop = false
        private set

    /** Returns true when [event] moves the image: a finger moved, and the gesture has passed the touch slop. */
    fun add(event: PointerEvent): Boolean {
        val isMove = event.changes.any { it.pressed && it.previousPressed && it.positionChanged() }
        if (isMove) {
            pan += event.calculatePan()
            zoom *= event.calculateZoom()
            lastMoveMillis = event.changes.first().uptimeMillis
            // The sum of the movements, not the place of a finger: it does not jump when a second finger is lifted.
            tracker.addPosition(lastMoveMillis, pan)
            isPastSlop = isPastSlop || pan.getDistance() > touchSlop || abs(1f - zoom) * ZOOM_SLOP_PX > touchSlop
        }
        return isMove && isPastSlop
    }

    fun velocity(
        lastEvent: PointerEvent,
        maximum: Float,
    ): Velocity {
        val stillMillis = lastEvent.changes.first().uptimeMillis - lastMoveMillis
        return if (stillMillis > STOPPED_FINGER_MS) {
            Velocity.Zero
        } else {
            tracker.calculateVelocity(Velocity(maximum, maximum))
        }
    }
}
