@file:Suppress("TooManyFunctions") // One function per group of the panel.

package org.vndba.feature.vnlist

import androidx.annotation.StringRes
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import org.vndba.data.vnlist.model.SortDirection
import org.vndba.data.vnlist.model.VnListStatus
import org.vndba.data.vnlist.model.WishlistGroup
import org.vndba.domain.designsystem.card.VnCardLabelUi
import org.vndba.domain.designsystem.card.color
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.message.asString

/** The parts of the colour of a label that draw the border of its chip, and the background of a selected one. */
private const val TONE_BORDER_ALPHA = 0.5f
private const val TONE_SELECTED_ALPHA = 0.24f

private val ChipGap = 6.dp

/** The end of the header of the panel: the number of cards, in bold at its start, then the active filters. */
@Composable
internal fun AdvancedFiltersSummary(
    panel: VnListPanelUi,
    isStacked: Boolean,
    modifier: Modifier = Modifier,
) {
    val typography = MaterialTheme.typography
    val count = panel.count.asString()
    Column(modifier = modifier, horizontalAlignment = if (isStacked) Alignment.Start else Alignment.End) {
        Text(
            text =
                buildAnnotatedString {
                    append(count)
                    addStyle(SpanStyle(fontWeight = FontWeight.Bold), start = 0, end = panel.countNumber.length)
                },
            style = if (isStacked) typography.bodySmall else typography.bodyLarge,
        )
        panel.activeFilters?.let { Text(text = it.asString(), style = typography.bodySmall) }
    }
}

/** The controls of the panel, for the column of a `FloatingPanel`. */
@Composable
internal fun AdvancedFiltersContent(
    panel: VnListPanelUi,
    onAction: (VnListPanelAction) -> Unit,
) {
    SectionTitle(AppIcon.Sort, stringResource(R.string.vnlist_sort_by))
    SortChips(selected = panel.sort, onAction = onAction)
    DirectionButtons(selected = panel.direction, onAction = onAction)
    HorizontalDivider(modifier = Modifier.padding(top = 6.dp))
    SectionTitle(AppIcon.Filter, stringResource(R.string.vnlist_filter_by)) {
        if (panel.activeFilters != null) {
            TextButton(onClick = { onAction(VnListPanelAction.ClearFilters) }) {
                Text(stringResource(R.string.vnlist_clear_all))
            }
        }
    }
    GroupTitle(R.string.vnlist_group_status)
    ChipRow {
        VnListStatus.entries.forEach { status ->
            LabelChip(status.label(), isSelected = status == panel.status) {
                onAction(VnListPanelAction.ToggleStatus(status))
            }
        }
    }
    GroupTitle(R.string.vnlist_group_wishlist)
    ChipRow {
        WishlistGroup.entries.forEach { wishlist ->
            LabelChip(wishlist.label(), isSelected = wishlist == panel.wishlist) {
                onAction(VnListPanelAction.ToggleWishlist(wishlist))
            }
        }
    }
    GroupTitle(R.string.vnlist_group_votes)
    VoteChips(panel, onAction)
    if (panel.customLabels.isNotEmpty()) {
        GroupTitle(R.string.vnlist_group_labels)
        CustomLabelChips(panel.customLabels, onAction)
    }
}

@Composable
private fun SortChips(
    selected: VnListSortOption,
    onAction: (VnListPanelAction) -> Unit,
) {
    ChipRow {
        VnListSortOption.entries.forEach { option ->
            PlainChip(stringResource(option.text()), isSelected = option == selected) {
                onAction(VnListPanelAction.SelectSort(option))
            }
        }
    }
}

@Composable
private fun DirectionButtons(
    selected: SortDirection,
    onAction: (VnListPanelAction) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SortDirection.entries.forEachIndexed { index, direction ->
            SegmentedButton(
                selected = direction == selected,
                onClick = { onAction(VnListPanelAction.SelectDirection(direction)) },
                shape = SegmentedButtonDefaults.itemShape(index, SortDirection.entries.size),
                icon = {},
            ) {
                Text(text = stringResource(direction.text()), overflow = TextOverflow.Ellipsis, maxLines = 1)
            }
        }
    }
}

@Composable
private fun VoteChips(
    panel: VnListPanelUi,
    onAction: (VnListPanelAction) -> Unit,
) {
    ChipRow {
        PlainChip(stringResource(R.string.vnlist_any_vote), panel.isAnyVoteSelected) {
            onAction(VnListPanelAction.ToggleAnyVote)
        }
        PlainChip(stringResource(R.string.vnlist_no_vote), panel.isNoVoteSelected) {
            onAction(VnListPanelAction.ToggleNoVote)
        }
        VoteChipNumbers.forEach { number ->
            PlainChip("$number", isSelected = number in panel.voteNumbers, minTextWidth = 16.dp) {
                onAction(VnListPanelAction.ToggleVote(number))
            }
        }
    }
}

@Composable
private fun CustomLabelChips(
    labels: ImmutableList<VnListLabelUi>,
    onAction: (VnListPanelAction) -> Unit,
) {
    ChipRow {
        labels.forEach { label ->
            PlainChip(label.name, label.isSelected) { onAction(VnListPanelAction.ToggleLabel(label.id)) }
        }
    }
}

/** "Sort by" or "Filter by". [end] is at the end of the row. */
@Composable
private fun SectionTitle(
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

@Composable
private fun GroupTitle(
    @StringRes textId: Int,
) {
    Text(
        text = stringResource(textId),
        modifier = Modifier.padding(top = 6.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelLarge,
    )
}

/** Without the minimum size of Material, which would add 16 dp between two lines of chips. */
@Composable
private fun ChipRow(content: @Composable () -> Unit) {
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
private fun PlainChip(
    text: String,
    isSelected: Boolean,
    minTextWidth: Dp = Dp.Unspecified,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = {
            Box(modifier = Modifier.widthIn(min = minTextWidth), contentAlignment = Alignment.Center) { ChipText(text) }
        },
        modifier = Modifier.height(chipHeight()),
    )
}

/** A chip in the colour of its label, as on a card. */
@Composable
private fun LabelChip(
    label: VnCardLabelUi,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val color = label.tone.color()
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { ChipText(label.text.asString()) },
        modifier = Modifier.height(chipHeight()),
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
private fun chipHeight(): Dp = with(LocalDensity.current) { maxOf(32.dp, 20.sp.toDp() + 12.dp) }

@StringRes
private fun VnListSortOption.text(): Int =
    when (this) {
        VnListSortOption.Id -> R.string.vnlist_sort_id
        VnListSortOption.Title -> R.string.vnlist_sort_title
        VnListSortOption.ReleaseDate -> R.string.vnlist_sort_release_date
        VnListSortOption.Length -> R.string.vnlist_sort_length
        VnListSortOption.Popularity -> R.string.vnlist_sort_popularity
        VnListSortOption.Rating -> R.string.vnlist_sort_rating
        VnListSortOption.Status -> R.string.vnlist_sort_status
        VnListSortOption.Vote -> R.string.vnlist_sort_vote
    }

@StringRes
private fun SortDirection.text(): Int =
    when (this) {
        SortDirection.Ascending -> R.string.vnlist_ascending
        SortDirection.Descending -> R.string.vnlist_descending
    }
