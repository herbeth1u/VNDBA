package org.vndba.feature.vnlist

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import org.vndba.data.vnlist.model.SortDirection
import org.vndba.data.vnlist.model.VnListStatus
import org.vndba.data.vnlist.model.WishlistGroup
import org.vndba.domain.designsystem.card.VnCardUi
import org.vndba.domain.designsystem.message.UiText

/** What the body of the screen shows. */
enum class VnListScreenStatus { Loading, NotConnected, TokenRejected, FirstSync, FirstSyncFailed, Empty, Content }

/** The failure of the last synchronisation, ready to be shown. */
data class VnListFailureUi(
    val isOffline: Boolean,
    val title: UiText,
    val message: UiText,
)

/** What the Screen shows (ARCH-STATE-7). The text of the filter field is not here: it has its own flow. */
data class VnListUiState(
    val status: VnListScreenStatus,
    val canRefresh: Boolean = false,
    val isRefreshing: Boolean = false,
    val showTokenRejected: Boolean = false,
    val showLimitedAccess: Boolean = false,
    val failure: VnListFailureUi? = null,
    /** Why the local list is incomplete, or null when it is complete (`L5-I20`). */
    val incomplete: UiText? = null,
    val cards: ImmutableList<VnCardUi> = persistentListOf(),
    /** One label per item of the list, the banners included. */
    val indexLabels: ImmutableList<String> = persistentListOf(),
    /** Changes with the sort, the filters and the text: the list then goes back to its top. */
    val selectionKey: String = "",
    /** Not null exactly when [status] is [VnListScreenStatus.Content]. */
    val panel: VnListPanelUi? = null,
    /** The page of VNDB that creates a token. */
    val tokenPageUrl: String,
)

/** The panel "Advanced filters": its header, then the state of every control. */
data class VnListPanelUi(
    /** The formatted number, which is the start of [count]. */
    val countNumber: String,
    val count: UiText,
    /** Null when no filter is active. */
    val activeFilters: UiText?,
    val sort: VnListSortOption,
    val direction: SortDirection,
    val status: VnListStatus?,
    val wishlist: WishlistGroup?,
    val isAnyVoteSelected: Boolean,
    val isNoVoteSelected: Boolean,
    val voteNumbers: ImmutableSet<Int>,
    val customLabels: ImmutableList<VnListLabelUi>,
)

data class VnListLabelUi(
    val id: Int,
    val name: String,
    val isSelected: Boolean,
)

/** The eight chips of "Sort by", in this order. The title follows the "Language of titles". */
enum class VnListSortOption { Id, Title, ReleaseDate, Length, Popularity, Rating, Status, Vote }

/** What the user does in the panel. */
sealed interface VnListPanelAction {
    data class SelectSort(
        val sort: VnListSortOption,
    ) : VnListPanelAction

    data class SelectDirection(
        val direction: SortDirection,
    ) : VnListPanelAction

    data class ToggleStatus(
        val status: VnListStatus,
    ) : VnListPanelAction

    data class ToggleWishlist(
        val wishlist: WishlistGroup,
    ) : VnListPanelAction

    data object ToggleAnyVote : VnListPanelAction

    data object ToggleNoVote : VnListPanelAction

    data class ToggleVote(
        val number: Int,
    ) : VnListPanelAction

    data class ToggleLabel(
        val id: Int,
    ) : VnListPanelAction

    data object ClearFilters : VnListPanelAction
}
