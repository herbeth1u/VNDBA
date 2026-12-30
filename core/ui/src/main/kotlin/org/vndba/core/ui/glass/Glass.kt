package org.vndba.core.ui.glass

import android.os.Build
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
 * shift of the image in this edge. The blur depends on the technique: [blur] is its radius in the shader, [shrink] the
 * reduction that blurs in the layers, where 4 dp blurs more than 2 dp.
 */
@Immutable
data class GlassLens(
    val radius: Dp,
    val band: Dp,
    val power: Dp,
    val shrink: Dp = 4.dp,
    val blur: Dp = 6.dp,
)

/**
 * Draws the glass under the content of the element: the blurred and bent backdrop, then [tint], then an edge in [rim].
 * A shader draws it from API 33, and layers draw it below (ADR 0037).
 */
@Composable
fun Modifier.glass(
    backdrop: GlassBackdrop,
    tint: Color,
    rim: Color,
    lens: GlassLens,
): Modifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        shaderGlass(backdrop, tint, rim, lens)
    } else {
        layeredGlass(backdrop, tint, rim, lens)
    }
