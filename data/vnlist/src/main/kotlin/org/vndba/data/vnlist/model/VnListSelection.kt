@file:Suppress("TooManyFunctions") // The filter, the keys and one comparator per kind of order: small pure functions.

package org.vndba.data.vnlist.model

import org.vndba.support.vndbmodel.Released

/** The key of `Tba`: larger than the largest dated key, 99999999. */
private const val RELEASED_KEY_TBA = 100_000_000L

/** The day written into the key of a `YearAndMonth`, and the month and day written into the key of a `YearOnly`. */
private const val RELEASED_KEY_MONTH_FILL = 99L
private const val RELEASED_KEY_YEAR_FILL = 9999L
private const val YEAR_FACTOR = 10_000L
private const val MONTH_FACTOR = 100L

/**
 * Keeps the cards that match [criteria], then sorts them by `criteria.sort` and `criteria.direction`. The result is a
 * new list: the receiver and its cards do not change. The ties go to the id ascending, except those of the status,
 * which go to the entry changed last, then to the id (ADR 0033). A null key is last in both directions (ADR 0024).
 */
fun List<VnListCard>.applyCriteria(criteria: VnListCriteria): List<VnListCard> =
    filter { it.matches(criteria) }.sortedWith(criteria.comparator())

/** The key of the release date sort, or null for no date or an unrecognised date. */
internal fun releasedSortKey(released: Released?): Long? =
    when (released) {
        null, is Released.Unrecognised -> {
            null
        }

        Released.Tba -> {
            RELEASED_KEY_TBA
        }

        is Released.YearOnly -> {
            released.year * YEAR_FACTOR + RELEASED_KEY_YEAR_FILL
        }

        is Released.YearAndMonth -> {
            released.year * YEAR_FACTOR + released.month * MONTH_FACTOR + RELEASED_KEY_MONTH_FILL
        }

        is Released.FullDate -> {
            released.year * YEAR_FACTOR + released.month * MONTH_FACTOR + released.day
        }
    }

private fun VnListCard.matches(criteria: VnListCriteria): Boolean =
    (criteria.status == null || criteria.status.label in labels) &&
        (criteria.wishlist == null || criteria.wishlist.label in labels) &&
        (criteria.votes.isEmpty() || criteria.votes.any { it.selects(vote) }) &&
        (criteria.customLabelIds.isEmpty() || labels.any { it.id in criteria.customLabelIds })

private fun VoteSelection.selects(vote: Int?): Boolean =
    when (this) {
        VoteSelection.AnyVote -> vote != null
        VoteSelection.NoVote -> vote == null
        is VoteSelection.Range -> vote != null && vote in min..max
    }

private fun VnListCriteria.comparator(): Comparator<VnListCard> {
    val ascending = direction == SortDirection.Ascending
    return when (sort) {
        VnListSort.Id -> orderBy(ascending) { it.id.number }
        VnListSort.TitleRomanized -> orderBy(ascending) { it.titleKey }
        VnListSort.TitleOriginal -> orderBy(ascending) { it.originalKey }
        VnListSort.ReleaseDate -> orderBy(ascending) { it.releasedKey }
        VnListSort.Length -> lengthOrder(ascending)
        VnListSort.Popularity -> orderBy(ascending) { it.votecount }
        VnListSort.Rating -> orderBy(ascending) { it.rating }
        VnListSort.Status -> statusOrder(ascending)
        VnListSort.Vote -> orderBy(ascending) { it.vote }
    }
}

private fun idAscending(
    a: VnListCard,
    b: VnListCard,
): Int = a.id.number.compareTo(b.id.number)

/** Compares two possibly null values: a null is last whatever the direction. 0 when both are null or equal. */
private fun <T : Comparable<T>> compareNullable(
    ascending: Boolean,
    a: T?,
    b: T?,
): Int =
    when {
        a == null && b == null -> 0
        a == null -> 1
        b == null -> -1
        ascending -> a.compareTo(b)
        else -> b.compareTo(a)
    }

/** A tie is decided by the id ascending, in both directions. */
private fun <K : Comparable<K>> orderBy(
    ascending: Boolean,
    key: (VnListCard) -> K?,
): Comparator<VnListCard> =
    Comparator { a, b ->
        compareNullable(ascending, key(a), key(b)).takeIf { it != 0 } ?: idAscending(a, b)
    }

/** Minutes of 0 or less are not known, as in the band. */
private val VnListCard.knownMinutes: Int?
    get() = lengthMinutes?.takeIf { it > 0 }

/** The band first, then the known minutes before the unknown ones, then the id. */
private fun lengthOrder(ascending: Boolean): Comparator<VnListCard> =
    Comparator { a, b ->
        val byBand = compareNullable(ascending, a.lengthBand, b.lengthBand)
        val byMinutes = if (byBand == 0) compareNullable(ascending, a.knownMinutes, b.knownMinutes) else byBand
        byMinutes.takeIf { it != 0 } ?: idAscending(a, b)
    }

/** The status first, then the entry changed last, whatever the direction, then the id (ADR 0033). */
private fun statusOrder(ascending: Boolean): Comparator<VnListCard> =
    Comparator { a, b ->
        val byStatus = compareNullable(ascending, a.status, b.status)
        val byChange = if (byStatus == 0) b.lastmod.compareTo(a.lastmod) else byStatus
        byChange.takeIf { it != 0 } ?: idAscending(a, b)
    }
