package org.vndba.core.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.vndba.core.ui.preview.PreviewSurface

private const val PREVIEW_TINT_ALPHA = 0.5f

/** The width in pixels of a pair of stripes. */
private const val STRIPES_PX = 60f

private val PreviewLenses =
    listOf(
        DpSize(280.dp, 56.dp) to GlassLens(radius = 28.dp, band = 16.dp, power = 24.dp),
        DpSize(280.dp, 48.dp) to GlassLens(radius = 24.dp, band = 16.dp, power = 20.dp),
        DpSize(80.dp, 32.dp) to GlassLens(radius = 16.dp, band = 10.dp, power = 12.dp, shrink = 2.dp, blur = 3.dp),
        DpSize(40.dp, 40.dp) to GlassLens(radius = 20.dp, band = 12.dp, power = 12.dp, shrink = 2.dp, blur = 2.dp),
    )

/** One box per lens over stripes, so that the bend of the edge is seen. */
@PreviewLightDark
@Composable
private fun GlassPreview() = PreviewOf { backdrop, tint, rim, lens -> glass(backdrop, tint, rim, lens) }

/** The glass of the versions below API 33. */
@PreviewLightDark
@Composable
private fun LayeredGlassPreview() = PreviewOf { backdrop, tint, rim, lens -> layeredGlass(backdrop, tint, rim, lens) }

@Composable
private fun PreviewOf(glass: @Composable Modifier.(GlassBackdrop, Color, Color, GlassLens) -> Modifier) {
    PreviewSurface {
        val colors = MaterialTheme.colorScheme
        val backdrop = rememberGlassBackdrop { }
        val stripes =
            Brush.horizontalGradient(
                0f to colors.primary,
                0.5f to colors.primary,
                0.5f to colors.tertiaryContainer,
                1f to colors.tertiaryContainer,
                endX = STRIPES_PX,
                tileMode = TileMode.Repeated,
            )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .glassSource(backdrop)
                    .background(stripes),
        )
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            PreviewLenses.forEach { (size, lens) ->
                Box(
                    modifier =
                        Modifier
                            .size(size)
                            .glass(backdrop, colors.surface.copy(alpha = PREVIEW_TINT_ALPHA), colors.onPrimary, lens),
                )
            }
        }
    }
}
