package org.vndba.domain.designsystem.glass

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.vndba.core.ui.glass.GlassBackdrop
import org.vndba.core.ui.glass.GlassLens
import org.vndba.core.ui.glass.glass
import org.vndba.domain.designsystem.theme.VndbaTheme

/** The kinds of glass elements (`UI-13`): the only place that gives a size or a tint to the glass. */
enum class GlassStyle(
    internal val lens: GlassLens,
    internal val tintAlpha: Float,
) {
    Field(GlassLens(radius = 28.dp, band = 16.dp, power = 24.dp, shrink = 4.dp, blur = 8.dp), tintAlpha = 0.58f),
    Capsule(GlassLens(radius = 24.dp, band = 16.dp, power = 20.dp, shrink = 4.dp, blur = 6.dp), tintAlpha = 0.66f),
    Counter(GlassLens(radius = 16.dp, band = 10.dp, power = 12.dp, shrink = 2.dp, blur = 3.dp), tintAlpha = 0.55f),
    RoundButton(GlassLens(radius = 20.dp, band = 12.dp, power = 12.dp, shrink = 2.dp, blur = 2.dp), tintAlpha = 0.55f),
}

/** Glass of the [style], tinted with [container] at the alpha of the style, with an edge in the token `glassRim`. */
@Composable
fun Modifier.glassSurface(
    backdrop: GlassBackdrop,
    style: GlassStyle,
    container: Color,
): Modifier =
    glass(
        backdrop = backdrop,
        tint = container.copy(alpha = style.tintAlpha),
        rim = VndbaTheme.colors.glassRim,
        lens = style.lens,
    )
