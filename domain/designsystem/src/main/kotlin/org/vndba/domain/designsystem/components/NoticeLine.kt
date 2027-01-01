package org.vndba.domain.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.preview.PreviewSurface

private val NoticeShape = RoundedCornerShape(12.dp)

/** A line that says what is hidden or filtered, with a word that changes it. The whole line is the button. */
@Suppress("LongParameterList") // The contract of lot L9, block 11.
@Composable
fun NoticeLine(
    icon: AppIcon,
    text: String,
    action: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(NoticeShape)
                .background(scheme.surfaceContainerHigh)
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Decorative: the text says the same thing.
        Icon(
            painter = icon.painter(),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = scheme.onSurfaceVariant,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = text, color = scheme.onSurface, style = typography.bodyMedium)
            detail?.let { Text(text = it, color = scheme.onSurfaceVariant, style = typography.bodySmall) }
        }
        Text(text = action, color = scheme.primary, style = typography.labelLarge)
    }
}

@PreviewLightDark
@Composable
private fun NoticeLinePreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NoticeLine(AppIcon.VisibilityOff, text = "13 spoilers hidden", action = "Change", onClick = {})
            NoticeLine(
                icon = AppIcon.Filter,
                text = "12 of 71 releases",
                action = "Change",
                onClick = {},
                detail = "English or French \u2022 Windows",
            )
        }
    }
}
