package org.vndba.domain.designsystem.chip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.catalog.CatalogChipShape
import org.vndba.domain.designsystem.catalog.PLATFORM_CHIP_ALPHA
import org.vndba.domain.designsystem.preview.PreviewSurface

/** A short neutral mark, such as "Patch". */
@Composable
fun MarkChip(
    text: String,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        text = text,
        modifier =
            modifier
                .background(color.copy(alpha = PLATFORM_CHIP_ALPHA), CatalogChipShape)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        color = color,
        style = MaterialTheme.typography.labelMedium,
    )
}

@PreviewLightDark
@Composable
private fun MarkChipPreview() {
    PreviewSurface {
        FlowRow(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Unofficial", "Partial", "Patch", "Freeware").forEach { MarkChip(it) }
        }
    }
}
