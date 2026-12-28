package org.vndba.data.vnlist.model

/** Bounds, both included, of a raw vote. */
private const val VOTE_MIN = 10
private const val VOTE_MAX = 100

/** The smallest id of a custom label (`API-PIT-27`). */
internal const val CUSTOM_LABEL_MIN_ID = 10

/** The nine sort orders of My VN list (ADR 0024). */
enum class VnListSort { Id, TitleRomanized, TitleOriginal, ReleaseDate, Length, Popularity, Rating, Status, Vote }

enum class SortDirection { Ascending, Descending }

/** The ids of the labels 1 to 6, the same for every user (`API-PIT-26`). */
private const val LABEL_PLAYING = 1
private const val LABEL_FINISHED = 2
private const val LABEL_STALLED = 3
private const val LABEL_DROPPED = 4
private const val LABEL_WISHLIST = 5
private const val LABEL_BLACKLIST = 6

/** The four status labels (`API-PIT-26`: ids below 10 are the same for every user). */
enum class VnListStatus(
    val labelId: Int,
) {
    Playing(LABEL_PLAYING),
    Finished(LABEL_FINISHED),
    Stalled(LABEL_STALLED),
    Dropped(LABEL_DROPPED),
}

enum class WishlistGroup(
    val labelId: Int,
) {
    Wishlist(LABEL_WISHLIST),
    Blacklist(LABEL_BLACKLIST),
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
        require(customLabelIds.all { it >= CUSTOM_LABEL_MIN_ID }) {
            "A custom label id is $CUSTOM_LABEL_MIN_ID or more (API-PIT-27)"
        }
    }

    /** The same sort without any filter. */
    fun withoutFilters(): VnListCriteria = VnListCriteria(sort = sort, direction = direction)

    companion object {
        /** The first criteria of My VN list, and the only source of truth of this default: Playing first. */
        val Default: VnListCriteria = VnListCriteria(sort = VnListSort.Status, direction = SortDirection.Ascending)
    }
}
