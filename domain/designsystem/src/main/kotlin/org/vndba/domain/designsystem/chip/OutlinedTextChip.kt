package org.vndba.domain.designsystem.chip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.R
import org.vndba.domain.designsystem.preview.PreviewSurface
import org.vndba.domain.designsystem.theme.VndbaTheme

private val OutlineWidth = 1.dp
private val OutlineRadius = 8.dp
private val DashLength = 4.dp
private val DashGap = 3.dp

/** A name in an outline. With [isFalse], the outline is dashed and the name is struck through. */
@Composable
fun OutlinedTextChip(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    isFalse: Boolean = false,
) {
    val falseMark = stringResource(R.string.ds_false)
    Text(
        text = text,
        modifier =
            modifier
                .then(if (isFalse) Modifier.semantics { contentDescription = "$text, $falseMark" } else Modifier)
                .outline(color, isDashed = isFalse)
                .padding(horizontal = 12.dp, vertical = 7.dp),
        color = color,
        textDecoration = if (isFalse) TextDecoration.LineThrough else null,
        style = MaterialTheme.typography.labelLarge,
    )
}

/** `Modifier.border` has no dashes. */
private fun Modifier.outline(
    color: Color,
    isDashed: Boolean,
): Modifier =
    drawWithCache {
        val width = OutlineWidth.toPx()
        val dashes = PathEffect.dashPathEffect(floatArrayOf(DashLength.toPx(), DashGap.toPx()))
        val stroke = Stroke(width = width, pathEffect = dashes.takeIf { isDashed })
        // The stroke is drawn on both sides of its path: the path is half a stroke inside the bounds.
        val topLeft = Offset(width / 2, width / 2)
        val outline = Size(size.width - width, size.height - width)
        val radius = CornerRadius(OutlineRadius.toPx() - width / 2)
        onDrawBehind { drawRoundRect(color, topLeft, outline, radius, stroke) }
    }

@PreviewLightDark
@Composable
private fun OutlinedTextChipPreview() {
    PreviewSurface {
        FlowRow(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val colors = VndbaTheme.colors
            OutlinedTextChip("High School Student Protagonist", colors.accuracyHighest)
            OutlinedTextChip("Multiple Endings", colors.accuracyHigh)
            OutlinedTextChip("Comedy", colors.accuracyMedium)
            OutlinedTextChip("Baseball", colors.accuracyLow)
            OutlinedTextChip("Time Travel", colors.accuracyLowest)
            OutlinedTextChip("Without a rating", MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextChip("Only One Ending", colors.accuracyMedium, isFalse = true)
        }
    }
}
