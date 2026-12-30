package org.vndba.core.ui.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.vndba.core.ui.preview.PreviewSurface

@Composable
private fun PreviewPanel(
    isExpanded: Boolean,
    maxWidth: Dp = Dp.Unspecified,
    trailing: @Composable () -> Unit = {},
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
                trailing = trailing,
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
        Text(text = "48 items found", style = if (isStacked) typography.bodySmall else typography.bodyLarge)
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

/** Not stacked, then stacked: the end of the header stays at the end of the row. */
@PreviewLightDark
@Composable
private fun FloatingPanelTrailingPreview() {
    Column {
        for (maxWidth in listOf(Dp.Unspecified, 320.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                PreviewPanel(isExpanded = false, maxWidth = maxWidth) {
                    Text(text = "8.7", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}
