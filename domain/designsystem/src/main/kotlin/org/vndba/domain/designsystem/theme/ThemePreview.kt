package org.vndba.domain.designsystem.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.preview.PreviewSurface

/** Each colour role next to the colour that is drawn on it, so that the tokens can be approved from a screenshot. */
@Composable
private fun Swatch(
    name: String,
    background: Color,
    content: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(background).height(48.dp).padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text = name, color = content, style = MaterialTheme.typography.labelMedium)
    }
}

@PreviewLightDark
@Composable
private fun ColorRolesPreview() {
    PreviewSurface {
        val c = MaterialTheme.colorScheme
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Swatch("primary", c.primary, c.onPrimary, Modifier.weight(1f))
                Swatch("primaryContainer", c.primaryContainer, c.onPrimaryContainer, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Swatch("secondary", c.secondary, c.onSecondary, Modifier.weight(1f))
                Swatch("secondaryContainer", c.secondaryContainer, c.onSecondaryContainer, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Swatch("tertiary", c.tertiary, c.onTertiary, Modifier.weight(1f))
                Swatch("tertiaryContainer", c.tertiaryContainer, c.onTertiaryContainer, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Swatch("error", c.error, c.onError, Modifier.weight(1f))
                Swatch("errorContainer", c.errorContainer, c.onErrorContainer, Modifier.weight(1f))
            }
            Swatch("surface", c.surface, c.onSurface, Modifier.fillMaxWidth())
            Swatch("surfaceContainerLow", c.surfaceContainerLow, c.onSurface, Modifier.fillMaxWidth())
            Swatch("surfaceContainer", c.surfaceContainer, c.onSurface, Modifier.fillMaxWidth())
            Swatch("surfaceContainerHigh", c.surfaceContainerHigh, c.onSurface, Modifier.fillMaxWidth())
            Swatch("surfaceContainerHighest", c.surfaceContainerHighest, c.onSurface, Modifier.fillMaxWidth())
            Swatch("surfaceVariant", c.surfaceVariant, c.onSurfaceVariant, Modifier.fillMaxWidth())
            Swatch("inverseSurface", c.inverseSurface, c.inverseOnSurface, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {}) { Text("Button") }
                OutlinedButton(onClick = {}) { Text("Outlined") }
            }
            Text("Headline", style = MaterialTheme.typography.headlineSmall)
            Text("Body text on the surface", style = MaterialTheme.typography.bodyLarge)
        }
    }
}
