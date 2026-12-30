package org.vndba.domain.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.core.ui.glass.GlassBackdrop
import org.vndba.domain.designsystem.glass.GlassStyle
import org.vndba.domain.designsystem.glass.glassSurface
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.preview.PreviewSurface
import org.vndba.domain.designsystem.preview.StripedGlassSource

private const val DISABLED_ICON_ALPHA = 0.38f

/** A circle of glass of 40 dp in a target of 48 dp, over an image. A disabled button draws its icon at 0.38. */
@Suppress("LongParameterList") // The contract of lot L8, block 7.
@Composable
fun RoundIconButton(
    icon: AppIcon,
    contentDescription: String,
    backdrop: GlassBackdrop,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Box(
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .glassSurface(backdrop, GlassStyle.RoundButton, containerColor)
                .clip(CircleShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = icon.painter(),
            contentDescription = contentDescription,
            tint = if (enabled) contentColor else contentColor.copy(alpha = DISABLED_ICON_ALPHA),
        )
    }
}

@PreviewLightDark
@Composable
private fun RoundIconButtonPreview() {
    PreviewSurface {
        StripedGlassSource { backdrop ->
            Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundIconButton(AppIcon.Back, "Back", backdrop, onClick = {})
                RoundIconButton(AppIcon.Download, "Save the image", backdrop, onClick = {})
                RoundIconButton(AppIcon.Share, "Share the image", backdrop, onClick = {}, enabled = false)
            }
        }
    }
}
