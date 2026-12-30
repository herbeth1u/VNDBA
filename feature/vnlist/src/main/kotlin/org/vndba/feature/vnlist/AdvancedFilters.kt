@file:Suppress("TooManyFunctions") // One function per group of the panel.

package org.vndba.feature.vnlist

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import org.vndba.data.vnlist.model.SortDirection
import org.vndba.data.vnlist.model.VnListStatus
import org.vndba.data.vnlist.model.WishlistGroup
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.panel.FilterLabelChip
import org.vndba.domain.designsystem.panel.FilterPanelChip
import org.vndba.domain.designsystem.panel.PanelChipRow
import org.vndba.domain.designsystem.panel.PanelGroupTitle
import org.vndba.domain.designsystem.panel.PanelSectionTitle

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
    PanelSectionTitle(AppIcon.Sort, stringResource(R.string.vnlist_sort_by))
    SortChips(selected = panel.sort, onAction = onAction)
    DirectionButtons(selected = panel.direction, onAction = onAction)
    HorizontalDivider(modifier = Modifier.padding(top = 6.dp))
    PanelSectionTitle(AppIcon.Filter, stringResource(R.string.vnlist_filter_by)) {
        if (panel.activeFilters != null) {
            TextButton(onClick = { onAction(VnListPanelAction.ClearFilters) }) {
                Text(stringResource(R.string.vnlist_clear_all))
            }
        }
    }
    PanelGroupTitle(stringResource(R.string.vnlist_group_status))
    PanelChipRow {
        VnListStatus.entries.forEach { status ->
            FilterLabelChip(status.label(), isSelected = status == panel.status) {
                onAction(VnListPanelAction.ToggleStatus(status))
            }
        }
    }
    PanelGroupTitle(stringResource(R.string.vnlist_group_wishlist))
    PanelChipRow {
        WishlistGroup.entries.forEach { wishlist ->
            FilterLabelChip(wishlist.label(), isSelected = wishlist == panel.wishlist) {
                onAction(VnListPanelAction.ToggleWishlist(wishlist))
            }
        }
    }
    PanelGroupTitle(stringResource(R.string.vnlist_group_votes))
    VoteChips(panel, onAction)
    if (panel.customLabels.isNotEmpty()) {
        PanelGroupTitle(stringResource(R.string.vnlist_group_labels))
        CustomLabelChips(panel.customLabels, onAction)
    }
}

@Composable
private fun SortChips(
    selected: VnListSortOption,
    onAction: (VnListPanelAction) -> Unit,
) {
    PanelChipRow {
        VnListSortOption.entries.forEach { option ->
            FilterPanelChip(stringResource(option.text()), isSelected = option == selected) {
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
    PanelChipRow {
        FilterPanelChip(stringResource(R.string.vnlist_any_vote), panel.isAnyVoteSelected) {
            onAction(VnListPanelAction.ToggleAnyVote)
        }
        FilterPanelChip(stringResource(R.string.vnlist_no_vote), panel.isNoVoteSelected) {
            onAction(VnListPanelAction.ToggleNoVote)
        }
        VoteChipNumbers.forEach { number ->
            FilterPanelChip("$number", isSelected = number in panel.voteNumbers, minTextWidth = 16.dp) {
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
    PanelChipRow {
        labels.forEach { label ->
            FilterPanelChip(label.name, label.isSelected) { onAction(VnListPanelAction.ToggleLabel(label.id)) }
        }
    }
}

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
