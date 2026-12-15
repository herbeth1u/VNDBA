package org.vndba.domain.designsystem.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.preview.PreviewSurface

/**
 * The container of a card: shape, colour and elevation of the theme, and an optional click. It has no content design:
 * the card of a visual novel belongs to lot L7.
 */
@Composable
fun CardShell(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (onClick == null) {
        Card(modifier = modifier, content = content)
    } else {
        Card(onClick = onClick, modifier = modifier, content = content)
    }
}

@PreviewLightDark
@Composable
private fun CardShellPreview() {
    PreviewSurface {
        CardShell(modifier = Modifier.padding(16.dp), onClick = {}) {
            Text(text = "Card content", modifier = Modifier.padding(16.dp))
        }
    }
}
