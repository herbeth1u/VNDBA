@file:Suppress("TooManyFunctions") // One small conversion per kind of chip.

package org.vndba.feature.vnlist

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.vndba.core.common.formatInteger
import org.vndba.data.vnlist.model.SortDirection
import org.vndba.data.vnlist.model.VnLabel
import org.vndba.data.vnlist.model.VnListCriteria
import org.vndba.data.vnlist.model.VnListSort
import org.vndba.data.vnlist.model.VnListStatus
import org.vndba.data.vnlist.model.VoteSelection
import org.vndba.data.vnlist.model.WishlistGroup
import org.vndba.data.vnlist.model.voteChip
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.vnformatting.toUi

private const val HIGHEST_VOTE = 10

/** The chips are converted from the stored [criteria], and [after] converts them back: a composable sees neither. */
internal fun panelUi(
    criteria: VnListCriteria,
    customLabels: List<VnLabel>,
    count: Int,
): VnListPanelUi {
    val countNumber = formatInteger(count)
    return VnListPanelUi(
        countNumber = countNumber,
        count = UiText.Plural(R.plurals.vnlist_found, quantity = count, args = persistentListOf(countNumber)),
        activeFilters = activeFiltersText(criteria),
        sorts =
            VnListSortOption.entries
                .map { VnListSortUi(it, it.text(), isSelected = it == criteria.sort.option()) }
                .toImmutableList(),
        directions =
            VnListDirectionOption.entries
                .map { VnListDirectionUi(it, it.text(), isSelected = it.stored() == criteria.direction) }
                .toImmutableList(),
        statuses =
            VnListStatusOption.entries
                .map { VnListStatusUi(it, it.stored().label.toUi(), isSelected = it.stored() == criteria.status) }
                .toImmutableList(),
        wishlists =
            VnListWishlistOption.entries
                .map { VnListWishlistUi(it, it.stored().label.toUi(), isSelected = it.stored() == criteria.wishlist) }
                .toImmutableList(),
        isAnyVoteSelected = VoteSelection.AnyVote in criteria.votes,
        isNoVoteSelected = VoteSelection.NoVote in criteria.votes,
        votes =
            (1..HIGHEST_VOTE)
                .map { VnListVoteUi(it, text = "$it", isSelected = voteChip(it) in criteria.votes) }
                .toImmutableList(),
        customLabels =
            customLabels
                .map { VnListLabelUi(it.id.id, it.label, isSelected = it.id.id in criteria.customLabelIds) }
                .toImmutableList(),
    )
}

private fun activeFiltersText(criteria: VnListCriteria): UiText? {
    val count =
        listOfNotNull(criteria.status, criteria.wishlist).size + criteria.votes.size + criteria.customLabelIds.size
    return if (count == 0) {
        null
    } else {
        UiText.Plural(R.plurals.vnlist_active_filters, quantity = count, args = persistentListOf(formatInteger(count)))
    }
}

private fun VnListSort.option(): VnListSortOption =
    when (this) {
        VnListSort.Id -> VnListSortOption.Id
        VnListSort.TitleRomanized, VnListSort.TitleOriginal -> VnListSortOption.Title
        VnListSort.ReleaseDate -> VnListSortOption.ReleaseDate
        VnListSort.Length -> VnListSortOption.Length
        VnListSort.Popularity -> VnListSortOption.Popularity
        VnListSort.Rating -> VnListSortOption.Rating
        VnListSort.Status -> VnListSortOption.Status
        VnListSort.Vote -> VnListSortOption.Vote
    }

/** The language of the titles is not stored: [sortList] applies the preference. */
private fun VnListSortOption.stored(): VnListSort =
    when (this) {
        VnListSortOption.Id -> VnListSort.Id
        VnListSortOption.Title -> VnListSort.TitleRomanized
        VnListSortOption.ReleaseDate -> VnListSort.ReleaseDate
        VnListSortOption.Length -> VnListSort.Length
        VnListSortOption.Popularity -> VnListSort.Popularity
        VnListSortOption.Rating -> VnListSort.Rating
        VnListSortOption.Status -> VnListSort.Status
        VnListSortOption.Vote -> VnListSort.Vote
    }

private fun VnListSortOption.text(): UiText =
    UiText.Resource(
        when (this) {
            VnListSortOption.Id -> R.string.vnlist_sort_id
            VnListSortOption.Title -> R.string.vnlist_sort_title
            VnListSortOption.ReleaseDate -> R.string.vnlist_sort_release_date
            VnListSortOption.Length -> R.string.vnlist_sort_length
            VnListSortOption.Popularity -> R.string.vnlist_sort_popularity
            VnListSortOption.Rating -> R.string.vnlist_sort_rating
            VnListSortOption.Status -> R.string.vnlist_sort_status
            VnListSortOption.Vote -> R.string.vnlist_sort_vote
        },
    )

private fun VnListDirectionOption.text(): UiText =
    UiText.Resource(
        when (this) {
            VnListDirectionOption.Ascending -> R.string.vnlist_ascending
            VnListDirectionOption.Descending -> R.string.vnlist_descending
        },
    )

private fun VnListDirectionOption.stored(): SortDirection =
    when (this) {
        VnListDirectionOption.Ascending -> SortDirection.Ascending
        VnListDirectionOption.Descending -> SortDirection.Descending
    }

private fun VnListStatusOption.stored(): VnListStatus =
    when (this) {
        VnListStatusOption.Playing -> VnListStatus.Playing
        VnListStatusOption.Finished -> VnListStatus.Finished
        VnListStatusOption.Stalled -> VnListStatus.Stalled
        VnListStatusOption.Dropped -> VnListStatus.Dropped
    }

private fun VnListWishlistOption.stored(): WishlistGroup =
    when (this) {
        VnListWishlistOption.Wishlist -> WishlistGroup.Wishlist
        VnListWishlistOption.Blacklist -> WishlistGroup.Blacklist
    }

/** The criteria to store after [action]. A new sort keeps the direction. */
internal fun VnListCriteria.after(action: VnListPanelAction): VnListCriteria =
    when (action) {
        is VnListPanelAction.SelectSort -> copy(sort = action.sort.stored())
        is VnListPanelAction.SelectDirection -> copy(direction = action.direction.stored())
        is VnListPanelAction.ToggleStatus -> copy(status = action.status.stored().takeIf { it != status })
        is VnListPanelAction.ToggleWishlist -> copy(wishlist = action.wishlist.stored().takeIf { it != wishlist })
        VnListPanelAction.ToggleAnyVote -> copy(votes = votes.toggled(VoteSelection.AnyVote))
        VnListPanelAction.ToggleNoVote -> copy(votes = votes.toggled(VoteSelection.NoVote))
        is VnListPanelAction.ToggleVote -> copy(votes = votes.toggled(voteChip(action.number)))
        is VnListPanelAction.ToggleLabel -> copy(customLabelIds = customLabelIds.toggled(action.id))
        VnListPanelAction.ClearFilters -> withoutFilters()
    }

private fun <T> Set<T>.toggled(value: T): Set<T> = if (value in this) this - value else this + value
