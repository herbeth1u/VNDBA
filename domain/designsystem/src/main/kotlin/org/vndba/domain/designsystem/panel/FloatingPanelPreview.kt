package org.vndba.domain.designsystem.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.preview.PreviewSurface

@Composable
private fun PreviewPanel(
    isExpanded: Boolean,
    maxWidth: Dp = Dp.Unspecified,
) {
    PreviewSurface {
        Box(
            modifier = Modifier.widthIn(max = maxWidth).fillMaxSize(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            FloatingPanel(
                state = rememberFloatingPanelState(initiallyExpanded = isExpanded),
                title = "Advanced filters",
                maxHeight = 600.dp,
                bottomInset = 24.dp,
                summary = { isStacked -> PreviewSummary(isStacked) },
            ) {
                repeat(20) { Text(text = "Row ${it + 1}", modifier = Modifier.heightIn(min = 32.dp)) }
            }
        }
    }
}

@Composable
private fun PreviewSummary(isStacked: Boolean) {
    val typography = MaterialTheme.typography
    Column(horizontalAlignment = if (isStacked) Alignment.Start else Alignment.End) {
        Text(text = "48 visual novels found", style = if (isStacked) typography.bodySmall else typography.bodyLarge)
        Text(text = "4 active filters", style = typography.bodySmall)
    }
}

@PreviewLightDark
@Composable
private fun FloatingPanelCollapsedPreview() {
    PreviewPanel(isExpanded = false)
}

@PreviewLightDark
@Composable
private fun FloatingPanelExpandedPreview() {
    PreviewPanel(isExpanded = true)
}

@PreviewLightDark
@Composable
private fun FloatingPanelStackedPreview() {
    PreviewPanel(isExpanded = true, maxWidth = 320.dp)
}
