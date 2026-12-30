package org.vndba.domain.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout

/**
 * Hides what scrolls behind the status bar, whose height it has, also while the bar is hidden: it reads
 * `statusBarsIgnoringVisibility`. [color] is the background of the screen.
 *
 * The height is read in the layout phase, and the fade takes no touch. Not `windowInsetsTopHeight`: it leaves out the
 * insets that the parent has consumed, so the fade would have no height.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopFade(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
) {
    val statusBars = WindowInsets.statusBarsIgnoringVisibility
    val brush =
        remember(color) {
            Brush.verticalGradient(
                0f to color.copy(alpha = 0.94f),
                0.33f to color.copy(alpha = 0.90f),
                0.7f to color.copy(alpha = 0.6f),
                1f to color.copy(alpha = 0f),
            )
        }
    Spacer(
        modifier =
            modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val height = statusBars.getTop(this)
                    val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }.background(brush),
    )
}
