package org.vndba.domain.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.preview.PreviewSurface
import org.vndba.core.ui.R as CoreUiR

private const val OPEN_ROTATION = 180f

/** The head of a section that opens and closes. [count] and [detail] are ready to show. */
@Suppress("LongParameterList") // The contract of lot L9, block 11.
@Composable
fun SectionHeader(
    title: String,
    isOpen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    count: String? = null,
    detail: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val state = stringResource(if (isOpen) CoreUiR.string.ui_panel_expanded else CoreUiR.string.ui_panel_collapsed)
    val rotation by animateFloatAsState(if (isOpen) OPEN_ROTATION else 0f, label = "sectionChevron")
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics {
                    heading()
                    stateDescription = state
                }.heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f, fill = false).alignByBaseline(),
                    color = scheme.primary,
                    style = typography.titleMedium,
                )
                count?.let {
                    Text(
                        text = it,
                        modifier = Modifier.alignByBaseline(),
                        color = scheme.onSurfaceVariant,
                        style = typography.bodyMedium,
                    )
                }
            }
            detail?.let { Text(text = it, color = scheme.onSurfaceVariant, style = typography.bodySmall) }
        }
        Icon(
            painter = painterResource(CoreUiR.drawable.ui_ic_expand_more),
            contentDescription = null,
            modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = rotation },
            tint = scheme.onSurfaceVariant,
        )
    }
}

@PreviewLightDark
@Composable
private fun SectionHeaderPreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(16.dp)) {
            SectionHeader(title = "Traits", isOpen = true, onToggle = {}, count = "55")
            SectionHeader(title = "Visual novels", isOpen = false, onToggle = {})
            SectionHeader(
                title = "Steam",
                isOpen = false,
                onToggle = {},
                count = "12",
                detail = "English \u2022 Official",
            )
        }
    }
}
