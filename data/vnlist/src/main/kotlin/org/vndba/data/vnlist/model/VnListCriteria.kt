package org.vndba.data.vnlist.model

import org.vndba.support.vndbmodel.LabelId

/** Bounds, both included, of a raw vote. */
private const val VOTE_MIN = 10
private const val VOTE_MAX = 100

/** The nine sort orders of My VN list (ADR 0024). */
enum class VnListSort { Id, TitleRomanized, TitleOriginal, ReleaseDate, Length, Popularity, Rating, Status, Vote }

enum class SortDirection { Ascending, Descending }

/** The four status labels, in the order of the sort. */
enum class VnListStatus(
    val label: LabelId.BuiltIn,
) {
    Playing(LabelId.BuiltIn.Playing),
    Finished(LabelId.BuiltIn.Finished),
    Stalled(LabelId.BuiltIn.Stalled),
    Dropped(LabelId.BuiltIn.Dropped),
}

enum class WishlistGroup(
    val label: LabelId.BuiltIn,
) {
    Wishlist(LabelId.BuiltIn.Wishlist),
    Blacklist(LabelId.BuiltIn.Blacklist),
}

sealed interface VoteSelection {
    /** The entry has a vote. */
    data object AnyVote : VoteSelection

    /** The entry has no vote. */
    data object NoVote : VoteSelection

    /** The raw vote, 10 to 100, is between [min] and [max], both included. */
    data class Range(
        val min: Int,
        val max: Int,
    ) : VoteSelection {
        init {
            require(min in VOTE_MIN..VOTE_MAX && max in min..VOTE_MAX) {
                "A vote range is within $VOTE_MIN..$VOTE_MAX and min <= max, was $min..$max"
            }
        }
    }
}

/**
 * What the screen asks of the list: the filters of the four groups and one sort. The groups combine with AND; inside
 * [votes] and [customLabelIds] the values combine with OR. [status] and [wishlist] hold one value at most.
 * `VnListCriteria()` is "no filter, sorted by id ascending"; [Default] is what the screen shows until the user changes
 * it.
 */
data class VnListCriteria(
    val sort: VnListSort = VnListSort.Id,
    val direction: SortDirection = SortDirection.Ascending,
    val status: VnListStatus? = null,
    val wishlist: WishlistGroup? = null,
    val votes: Set<VoteSelection> = emptySet(),
    val customLabelIds: Set<Int> = emptySet(),
) {
    init {
        require(customLabelIds.all { LabelId.of(it) is LabelId.Custom }) {
            "Not only custom labels: $customLabelIds (API-PIT-27)"
        }
    }

    /** The same sort without any filter. */
    fun withoutFilters(): VnListCriteria = VnListCriteria(sort = sort, direction = direction)

    companion object {
        /** The first criteria of My VN list, and the only source of truth of this default: Playing first. */
        val Default: VnListCriteria = VnListCriteria(sort = VnListSort.Status, direction = SortDirection.Ascending)
    }
}
