package org.vndba.core.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

internal const val GLASS_RINGS: Int = 14

/** The smallest divisor of the scale of a ring, so that the image is never enlarged more than five times. */
private const val MIN_RING_DIVISOR = 0.2f

/** The distance between two of the nine copies that make the blur, in pixels of the reduced image. */
private const val BLUR_STEP_PX = 1.6f

private val RimWidth = 1.2.dp

/** The part of a ring where its bend is computed: its middle. */
private const val RING_MIDDLE = 0.5f

/** The edge, from the top left to the bottom right: the place on the diagonal and the alpha. */
@Suppress("MagicNumber") // A table: a name per number would say less than its two columns.
private val RimStops = listOf(0f to 0.75f, 0.45f to 0.15f, 0.6f to 0.15f, 1f to 0.6f)

/**
 * What is behind the glass elements of one window, recorded once and drawn again by each of them. [observe] reads the
 * states that move this content, for example a scroll.
 */
@Stable
class GlassBackdrop internal constructor(
    internal val layer: GraphicsLayer,
    internal val observe: State<() -> Any?>,
) {
    internal var position: Offset by mutableStateOf(Offset.Zero)
}

/** Each glass element calls [observeContent] in its draw phase: it reads the states, and its result is ignored. */
@Composable
fun rememberGlassBackdrop(observeContent: () -> Any?): GlassBackdrop {
    val layer = rememberGraphicsLayer()
    val observe = rememberUpdatedState(observeContent)
    return remember(layer, observe) { GlassBackdrop(layer, observe) }
}

/** On the content that passes behind the glass, before its background. A glass element is never inside this content. */
fun Modifier.glassSource(backdrop: GlassBackdrop): Modifier =
    onGloballyPositioned { backdrop.position = it.positionInRoot() }
        .drawWithContent {
            backdrop.layer.record { this@drawWithContent.drawContent() }
            drawLayer(backdrop.layer)
        }

/**
 * The shape of a glass. [radius] is the corner, [band] the width of the edge that bends the image, [power] the largest
 * shift of the image in this edge, [shrink] the reduction that blurs: 4 dp blurs more than 2 dp.
 */
@Immutable
data class GlassLens(
    val radius: Dp,
    val band: Dp,
    val power: Dp,
    val shrink: Dp = 4.dp,
)

/**
 * Draws the glass under the content of the element: the blurred and bent backdrop, then [tint], then an edge in [rim].
 * It uses layers, clips and scales only, so it is the same on every API level (ADR 0037).
 */
@Composable
fun Modifier.glass(
    backdrop: GlassBackdrop,
    tint: Color,
    rim: Color,
    lens: GlassLens,
): Modifier {
    val small = rememberGraphicsLayer()
    val soft = rememberGraphicsLayer()
    val position = remember { mutableStateOf(Offset.Zero) }
    return onGloballyPositioned { position.value = it.positionInRoot() }
        .drawWithCache {
            val shape = GlassShape(size, lens, density = this)
            val edge = rimBrush(rim, size)
            onDrawWithContent {
                backdrop.observe.value()
                if (size.minDimension > 0f) {
                    recordReduced(small, backdrop, position.value, shape)
                    recordBlurred(soft, small, shape)
                    drawBent(soft, shape)
                    drawRoundRect(color = tint, cornerRadius = CornerRadius(shape.radius))
                    drawRim(edge, shape)
                }
                drawContent()
            }
        }
}

/** One of the rings that bend the image: its distance from the edge in pixels, and the scale of the image inside it. */
internal data class GlassRing(
    val inset: Float,
    val scaleX: Float,
    val scaleY: Float,
)

internal fun glassRing(
    index: Int,
    size: Size,
    band: Float,
    power: Float,
): GlassRing {
    val t = 1f - (index + RING_MIDDLE) / GLASS_RINGS
    val bend = if (index == GLASS_RINGS - 1) 0f else 1f - sqrt(1f - t * t)

    fun scale(length: Float) = 1f / max(MIN_RING_DIVISOR, 1f - bend * power / (length / 2f))
    return GlassRing(inset = band * index / GLASS_RINGS, scaleX = scale(size.width), scaleY = scale(size.height))
}

/** What depends on the size of the element only: it is computed once, not at each frame. */
private class GlassShape(
    size: Size,
    lens: GlassLens,
    density: Density,
) {
    val shrink: Float = with(density) { lens.shrink.toPx() }
    val rimWidth: Float = with(density) { RimWidth.toPx() }
    val radius: Float = min(with(density) { lens.radius.toPx() }, size.minDimension / 2f)

    /** The size of the reduced image. */
    val lowSize = IntSize(ceil(size.width / shrink).toInt(), ceil(size.height / shrink).toInt())

    val rings: List<Pair<GlassRing, Path>> =
        if (size.minDimension <= 0f) {
            emptyList()
        } else {
            val band = with(density) { lens.band.toPx() }
            val power = with(density) { lens.power.toPx() }
            List(GLASS_RINGS) { index ->
                val ring = glassRing(index, size, band, power)
                val corner = CornerRadius(max(0f, radius - ring.inset))
                ring to Path().apply { addRoundRect(RoundRect(size.toRect().deflate(ring.inset), corner)) }
            }
        }
}

private fun rimBrush(
    rim: Color,
    size: Size,
): Brush =
    Brush.linearGradient(
        colorStops = Array(RimStops.size) { RimStops[it].first to rim.copy(alpha = RimStops[it].second) },
        start = Offset.Zero,
        end = Offset(size.width, size.height),
    )

private fun ContentDrawScope.recordReduced(
    small: GraphicsLayer,
    backdrop: GlassBackdrop,
    position: Offset,
    shape: GlassShape,
) {
    val shift = backdrop.position - position
    small.compositingStrategy = CompositingStrategy.Offscreen
    small.record(shape.lowSize) {
        scale(1f / shape.shrink, pivot = Offset.Zero) {
            translate(shift.x, shift.y) { drawLayer(backdrop.layer) }
        }
    }
}

/** Nine copies side by side, each with the alpha `1 / n`, give their mean. */
private fun ContentDrawScope.recordBlurred(
    soft: GraphicsLayer,
    small: GraphicsLayer,
    shape: GlassShape,
) {
    val bounds = Rect(Offset.Zero, shape.lowSize.toSize())
    soft.compositingStrategy = CompositingStrategy.Offscreen
    soft.record(shape.lowSize) {
        var count = 0
        for (y in -1..1) {
            for (x in -1..1) {
                count++
                val canvas = drawContext.canvas
                canvas.saveLayer(bounds, Paint().apply { alpha = 1f / count })
                translate(BLUR_STEP_PX * x, BLUR_STEP_PX * y) { drawLayer(small) }
                canvas.restore()
            }
        }
    }
}

private fun DrawScope.drawBent(
    soft: GraphicsLayer,
    shape: GlassShape,
) {
    shape.rings.forEach { (ring, path) ->
        clipPath(path) {
            scale(ring.scaleX, ring.scaleY) {
                scale(shape.shrink, pivot = Offset.Zero) { drawLayer(soft) }
            }
        }
    }
}

private fun DrawScope.drawRim(
    edge: Brush,
    shape: GlassShape,
) {
    val half = shape.rimWidth / 2f
    drawRoundRect(
        brush = edge,
        topLeft = Offset(half, half),
        size = Size(size.width - shape.rimWidth, size.height - shape.rimWidth),
        cornerRadius = CornerRadius(max(0f, shape.radius - half)),
        style = Stroke(shape.rimWidth),
    )
}
