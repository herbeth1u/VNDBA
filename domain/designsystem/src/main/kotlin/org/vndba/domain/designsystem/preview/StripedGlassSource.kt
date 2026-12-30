package org.vndba.domain.designsystem.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TileMode
import org.vndba.core.ui.glass.GlassBackdrop
import org.vndba.core.ui.glass.glassSource
import org.vndba.core.ui.glass.rememberGlassBackdrop

/** The width in pixels of a pair of stripes. */
private const val STRIPES_PX = 60f

/** For a preview in glass: stripes behind [content], so that the bend of the edge is seen. */
@Composable
internal fun StripedGlassSource(content: @Composable BoxScope.(GlassBackdrop) -> Unit) {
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
    Box {
        Box(modifier = Modifier.matchParentSize().glassSource(backdrop).background(stripes))
        content(backdrop)
    }
}
