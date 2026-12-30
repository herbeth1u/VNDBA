package org.vndba.core.ui.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil
import kotlin.math.min

/**
 * The lens, in AGSL. `d` is the distance to the edge of the rounded rectangle, negative inside, and `n` the direction
 * of the nearest edge. In the band, the image is read closer to the centre, a little less for the red and a little more
 * for the blue, as real glass does. The edge is lit from the top left and from the bottom right.
 */
private const val LENS = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float band;
uniform float power;
uniform float density;
layout(color) uniform half4 tint;
layout(color) uniform half4 rim;

float edgeDistance(float2 p) {
    float2 q = abs(p) - size * 0.5 + float2(radius);
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - radius;
}

half4 main(float2 c) {
    float2 p = c - size * 0.5;
    float d = edgeDistance(p);
    float2 dx = float2(1.0, 0.0);
    float2 dy = float2(0.0, 1.0);
    float2 g = float2(edgeDistance(p + dx) - edgeDistance(p - dx), edgeDistance(p + dy) - edgeDistance(p - dy));
    float2 n = g / max(length(g), 0.001);

    float t = clamp(1.0 + d / band, 0.0, 1.0);
    float2 shift = -n * (1.0 - sqrt(1.0 - t * t)) * power;
    half4 middle = content.eval(c + shift);
    half4 color = half4(content.eval(c + shift * 0.88).r, middle.g, content.eval(c + shift * 1.12).b, middle.a);
    color = color * (1.0 - tint.a) + half4(tint.rgb * tint.a, tint.a);

    float facing = abs(dot(n, normalize(float2(-0.5, -0.86))));
    float line = smoothstep(-1.6 * density, -0.2 * density, d) * (0.25 + 0.75 * facing);
    float light = (line * 0.55 + t * t * t * 0.10 * facing) * rim.a;
    color = min(color + half4(rim.rgb * light, light), half4(1.0));
    return color * (1.0 - smoothstep(-0.7, 0.7, d));
}
"""

/** The glass by a shader: the backdrop is blurred, then one pass bends it, tints it and draws its edge. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
internal fun Modifier.shaderGlass(
    backdrop: GlassBackdrop,
    tint: Color,
    rim: Color,
    lens: GlassLens,
): Modifier {
    val layer = rememberGraphicsLayer()
    val shader = remember { RuntimeShader(LENS) }
    val position = remember { mutableStateOf(Offset.Zero) }
    return onGloballyPositioned { position.value = it.positionInRoot() }
        .drawWithCache {
            val layerSize = IntSize(ceil(size.width).toInt(), ceil(size.height).toInt())
            if (size.minDimension > 0f) {
                shader.setLens(lens, size, density = this)
                shader.setColorUniform("tint", tint.toArgb())
                shader.setColorUniform("rim", rim.toArgb())
                layer.renderEffect = lensEffect(shader, lens.blur.toPx()).asComposeRenderEffect()
                layer.clip = true
            }
            onDrawWithContent {
                backdrop.observe.value()
                if (size.minDimension > 0f) {
                    val shift = backdrop.position - position.value
                    layer.record(layerSize) {
                        translate(shift.x, shift.y) { drawLayer(backdrop.layer) }
                    }
                    drawLayer(layer)
                }
                drawContent()
            }
        }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun RuntimeShader.setLens(
    lens: GlassLens,
    size: Size,
    density: Density,
) = with(density) {
    setFloatUniform("size", size.width, size.height)
    setFloatUniform("radius", min(lens.radius.toPx(), size.minDimension / 2f))
    setFloatUniform("band", lens.band.toPx())
    setFloatUniform("power", lens.power.toPx())
    setFloatUniform("density", this.density)
}

/** The effect keeps the uniforms that [shader] has now: a new value needs a new effect. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun lensEffect(
    shader: RuntimeShader,
    blurPx: Float,
): RenderEffect =
    RenderEffect.createChainEffect(
        RenderEffect.createRuntimeShaderEffect(shader, "content"),
        RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP),
    )
