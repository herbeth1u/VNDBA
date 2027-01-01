package org.vndba.feature.vnlist

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.vndba.domain.designsystem.card.VnCardLabelUi
import org.vndba.domain.designsystem.card.VnCardUi
import org.vndba.domain.designsystem.message.UiText

/** What the body of the screen shows. */
enum class VnListScreenStatus {
    Loading,
    NotConnected,
    TokenRejected,
    FirstSync,
    FirstSyncFailed,

    /** The data of the device cannot be read, and nothing was on the screen (ARCH-STATE-25). */
    ReadFailed,
    Empty,
    Content,
    ;

    /** The failure is the body of the screen, not a banner. */
    val isFailure: Boolean get() = this == FirstSyncFailed || this == ReadFailed
}

/** The failure of the last synchronisation or of a read of the device, ready to be shown. */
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
    val indexLabels: ImmutableList<UiText> = persistentListOf(),
    /** Changes with the sort, the filters and the text: the list then goes back to its top. */
    val selectionKey: String = "",
    /** Not null exactly when [status] is [VnListScreenStatus.Content]. */
    val panel: VnListPanelUi? = null,
    /** The page of VNDB that creates a token. */
    val tokenPageUrl: String,
)

/** The panel "Advanced filters": its header, then its chips, in the order of the screen and ready to be drawn. */
data class VnListPanelUi(
    /** The formatted number, which is the start of [count]. */
    val countNumber: String,
    val count: UiText,
    /** Null when no filter is active. */
    val activeFilters: UiText?,
    val sorts: ImmutableList<VnListSortUi>,
    val directions: ImmutableList<VnListDirectionUi>,
    val statuses: ImmutableList<VnListStatusUi>,
    val wishlists: ImmutableList<VnListWishlistUi>,
    val isAnyVoteSelected: Boolean,
    val isNoVoteSelected: Boolean,
    val votes: ImmutableList<VnListVoteUi>,
    val customLabels: ImmutableList<VnListLabelUi>,
)

data class VnListSortUi(
    val option: VnListSortOption,
    val text: UiText,
    val isSelected: Boolean,
)

data class VnListDirectionUi(
    val option: VnListDirectionOption,
    val text: UiText,
    val isSelected: Boolean,
)

data class VnListStatusUi(
    val option: VnListStatusOption,
    val label: VnCardLabelUi,
    val isSelected: Boolean,
)

data class VnListWishlistUi(
    val option: VnListWishlistOption,
    val label: VnCardLabelUi,
    val isSelected: Boolean,
)

data class VnListVoteUi(
    val number: Int,
    val text: String,
    val isSelected: Boolean,
)

data class VnListLabelUi(
    val id: Int,
    val name: String,
    val isSelected: Boolean,
)

/** The eight chips of "Sort by", in this order. The title follows the "Language of titles". */
enum class VnListSortOption { Id, Title, ReleaseDate, Length, Popularity, Rating, Status, Vote }

enum class VnListDirectionOption { Ascending, Descending }

enum class VnListStatusOption { Playing, Finished, Stalled, Dropped }

enum class VnListWishlistOption { Wishlist, Blacklist }

/** What the user does in the panel. */
sealed interface VnListPanelAction {
    data class SelectSort(
        val sort: VnListSortOption,
    ) : VnListPanelAction

    data class SelectDirection(
        val direction: VnListDirectionOption,
    ) : VnListPanelAction

    data class ToggleStatus(
        val status: VnListStatusOption,
    ) : VnListPanelAction

    data class ToggleWishlist(
        val wishlist: VnListWishlistOption,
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
