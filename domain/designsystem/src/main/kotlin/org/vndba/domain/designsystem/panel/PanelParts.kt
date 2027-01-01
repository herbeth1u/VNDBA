@file:Suppress("TooManyFunctions") // One function per part of a panel.

package org.vndba.domain.designsystem.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.vndba.domain.designsystem.card.LabelTone
import org.vndba.domain.designsystem.card.VnCardLabelUi
import org.vndba.domain.designsystem.card.color
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.preview.PreviewSurface

/** The parts of the colour of a label that draw the border of its chip, and the background of a selected one. */
private const val TONE_BORDER_ALPHA = 0.5f
private const val TONE_SELECTED_ALPHA = 0.24f

/** The same for a [ChoiceChip]: the border of a selected one, then the border and the text of an inactive one. */
private const val CHOICE_SELECTED_BORDER_ALPHA = 0.8f
private const val CHOICE_INACTIVE_BORDER_ALPHA = 0.3f
private const val CHOICE_INACTIVE_TEXT_ALPHA = 0.6f

private val ChipGap = 6.dp
private val ChoiceChipShape = RoundedCornerShape(8.dp)

/** The title of a part of a panel, with its icon. [end] is at the end of the row. */
@Composable
fun PanelSectionTitle(
    icon: AppIcon,
    text: String,
    end: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = icon.painter(), contentDescription = null, modifier = Modifier.size(20.dp))
        Text(text = text, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        end()
    }
}

/** The title of a group of chips. */
@Composable
fun PanelGroupTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(top = 6.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelLarge,
    )
}

/** Without the minimum size of Material, which would add 16 dp between two lines of chips. */
@Composable
fun PanelChipRow(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ChipGap),
            verticalArrangement = Arrangement.spacedBy(ChipGap),
        ) {
            content()
        }
    }
}

/** A chip with the colours of Material. */
@Composable
fun FilterPanelChip(
    text: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    minTextWidth: Dp = Dp.Unspecified,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = {
            Box(modifier = Modifier.widthIn(min = minTextWidth), contentAlignment = Alignment.Center) { ChipText(text) }
        },
        modifier = modifier.height(panelChipHeight()),
    )
}

/** A chip in the colour of its label, as on a card. */
@Composable
fun FilterLabelChip(
    label: VnCardLabelUi,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val color = label.tone.color()
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { ChipText(label.text.asString()) },
        modifier = Modifier.height(panelChipHeight()),
        colors =
            FilterChipDefaults.filterChipColors(
                labelColor = color,
                selectedContainerColor = color.copy(alpha = TONE_SELECTED_ALPHA),
                selectedLabelColor = color,
            ),
        border =
            FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = isSelected,
                borderColor = color.copy(alpha = TONE_BORDER_ALPHA),
            ),
    )
}

@Composable
private fun ChipText(text: String) = Text(text = text, overflow = TextOverflow.Ellipsis, maxLines = 1)

/** 32 dp, and more when the font is larger: the text of a chip is 20 sp high. */
@Composable
fun panelChipHeight(): Dp = with(LocalDensity.current) { maxOf(32.dp, 20.sp.toDp() + 12.dp) }

/** A value of an entry of the list. Without [onClick], the chip is inactive: it shows its value and takes no touch. */
@Composable
fun ChoiceChip(
    text: String,
    isSelected: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val isInactive = !isSelected && onClick == null
    val borderAlpha =
        when {
            isSelected -> CHOICE_SELECTED_BORDER_ALPHA
            isInactive -> CHOICE_INACTIVE_BORDER_ALPHA
            else -> TONE_BORDER_ALPHA
        }
    Box(
        modifier =
            modifier
                .height(panelChipHeight())
                .clip(ChoiceChipShape)
                .background(if (isSelected) color.copy(alpha = TONE_SELECTED_ALPHA) else Color.Transparent)
                .border(1.dp, color.copy(alpha = borderAlpha), ChoiceChipShape)
                .selectable(selected = isSelected, enabled = onClick != null, onClick = onClick ?: {})
                .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (isInactive) color.copy(alpha = CHOICE_INACTIVE_TEXT_ALPHA) else color,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** For each tone: selected, inactive, then active and not selected. */
@PreviewLightDark
@Composable
private fun ChoiceChipPreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LabelTone.entries.forEach { tone ->
                PanelChipRow {
                    ChoiceChip("Selected", isSelected = true, color = tone.color())
                    ChoiceChip("Inactive", isSelected = false, color = tone.color())
                    ChoiceChip("Active", isSelected = false, color = tone.color(), onClick = {})
                }
            }
        }
    }
}
