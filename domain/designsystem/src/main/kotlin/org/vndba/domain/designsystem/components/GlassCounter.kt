package org.vndba.domain.designsystem.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.core.ui.glass.GlassBackdrop
import org.vndba.domain.designsystem.glass.GlassStyle
import org.vndba.domain.designsystem.glass.glassSurface
import org.vndba.domain.designsystem.preview.PreviewSurface
import org.vndba.domain.designsystem.preview.StripedGlassSource

/** "2 / 11" in glass, over an image. TalkBack reads [contentDescription] in place of [text]. */
@Suppress("LongParameterList") // The contract of lot L8, block 7: the two colours have a default.
@Composable
fun GlassCounter(
    text: String,
    contentDescription: String,
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Text(
        text = text,
        modifier =
            modifier
                .semantics { this.contentDescription = contentDescription }
                .glassSurface(backdrop, GlassStyle.Counter, containerColor)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        color = contentColor,
        maxLines = 1,
        style = MaterialTheme.typography.labelLarge,
    )
}

@PreviewLightDark
@Composable
private fun GlassCounterPreview() {
    PreviewSurface {
        StripedGlassSource { backdrop ->
            GlassCounter("2 / 11", "Image 2 of 11", backdrop, Modifier.padding(16.dp))
        }
    }
}
