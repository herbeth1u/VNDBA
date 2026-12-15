package org.vndba.domain.designsystem.loading

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.components.CardShell
import org.vndba.domain.designsystem.preview.PreviewSurface

private const val SHIMMER_PERIOD_MILLIS = 1_200
private const val SHIMMER_BASE_ALPHA = 0.08f
private const val SHIMMER_HIGHLIGHT_ALPHA = 0.16f
private val ShimmerShape = RoundedCornerShape(8.dp)

/**
 * Draws a moving highlight over the bounds of the element, as a placeholder for content that has not arrived. It is
 * generic: the size and the shape come from the element it is applied to, so any feature can shape its own placeholder.
 * The highlight is drawn only (no recomposition per frame).
 */
@Composable
fun Modifier.shimmer(shape: Shape = ShimmerShape): Modifier {
    // Translucent tints of the content colour, so the block shows on any surface or card container.
    val content = MaterialTheme.colorScheme.onSurface
    val base = content.copy(alpha = SHIMMER_BASE_ALPHA)
    val highlight = content.copy(alpha = SHIMMER_HIGHLIGHT_ALPHA)
    val progress by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SHIMMER_PERIOD_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerProgress",
    )
    return drawBehind {
        // The band travels from fully left of the element to fully right of it.
        val start = -size.width + 2 * size.width * progress
        val brush =
            Brush.linearGradient(
                colors = listOf(base, highlight, base),
                start = Offset(start, 0f),
                end = Offset(start + size.width, 0f),
            )
        drawOutline(shape.createOutline(size, layoutDirection, this), brush)
    }
}

/** A plain shimmering block. Give it a size with [modifier]. */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = ShimmerShape,
) {
    Box(modifier = modifier.shimmer(shape))
}

/**
 * A card-shaped placeholder: an optional cover block on the left and [lineCount] text lines of decreasing width. It is
 * hidden from accessibility services because it holds no information.
 */
@Composable
fun CardPlaceholder(
    modifier: Modifier = Modifier,
    lineCount: Int = 3,
    showCover: Boolean = true,
) {
    CardShell(modifier = modifier.clearAndSetSemantics { }) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (showCover) ShimmerBox(modifier = Modifier.size(width = 64.dp, height = 96.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(lineCount) { index ->
                    val widthFraction = (1f - index * 0.2f).coerceAtLeast(0.3f)
                    ShimmerBox(modifier = Modifier.fillMaxWidth(widthFraction).height(16.dp))
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun CardPlaceholderPreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardPlaceholder()
            CardPlaceholder(lineCount = 2, showCover = false)
        }
    }
}
