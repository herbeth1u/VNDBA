@file:Suppress("TooManyFunctions") // One function per group of the panel.

package org.vndba.feature.vnlist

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
    SortChips(panel.sorts, onAction)
    DirectionButtons(panel.directions, onAction)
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
        panel.statuses.forEach { status ->
            FilterLabelChip(status.label, status.isSelected) { onAction(VnListPanelAction.ToggleStatus(status.option)) }
        }
    }
    PanelGroupTitle(stringResource(R.string.vnlist_group_wishlist))
    PanelChipRow {
        panel.wishlists.forEach { wishlist ->
            FilterLabelChip(wishlist.label, wishlist.isSelected) {
                onAction(VnListPanelAction.ToggleWishlist(wishlist.option))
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
    sorts: ImmutableList<VnListSortUi>,
    onAction: (VnListPanelAction) -> Unit,
) {
    PanelChipRow {
        sorts.forEach { sort ->
            FilterPanelChip(
                sort.text.asString(),
                sort.isSelected,
            ) { onAction(VnListPanelAction.SelectSort(sort.option)) }
        }
    }
}

@Composable
private fun DirectionButtons(
    directions: ImmutableList<VnListDirectionUi>,
    onAction: (VnListPanelAction) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        directions.forEachIndexed { index, direction ->
            SegmentedButton(
                selected = direction.isSelected,
                onClick = { onAction(VnListPanelAction.SelectDirection(direction.option)) },
                shape = SegmentedButtonDefaults.itemShape(index, directions.size),
                icon = {},
            ) {
                Text(text = direction.text.asString(), overflow = TextOverflow.Ellipsis, maxLines = 1)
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
        panel.votes.forEach { vote ->
            FilterPanelChip(vote.text, vote.isSelected, minTextWidth = 16.dp) {
                onAction(VnListPanelAction.ToggleVote(vote.number))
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
