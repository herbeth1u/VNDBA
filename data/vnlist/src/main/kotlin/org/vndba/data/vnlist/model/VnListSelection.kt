package org.vndba.data.vnlist.model

import org.vndba.support.vndbmodel.Released

/** Lower bound, included, of each length band from 2 to 5, in minutes. Project constants: VNDB gives no ranges. */
private const val LENGTH_BAND_2_MINUTES = 120
private const val LENGTH_BAND_3_MINUTES = 600
private const val LENGTH_BAND_4_MINUTES = 1800
private const val LENGTH_BAND_5_MINUTES = 3000

/** The key of `Tba`: larger than the largest dated key, 99999999. */
private const val RELEASED_KEY_TBA = 100_000_000L

/** The day written into the key of a `YearAndMonth`, and the month and day written into the key of a `YearOnly`. */
private const val RELEASED_KEY_MONTH_FILL = 99L
private const val RELEASED_KEY_YEAR_FILL = 9999L
private const val YEAR_FACTOR = 10_000L
private const val MONTH_FACTOR = 100L

/** `1` for the band of the shortest entries. */
private const val LENGTH_BAND_1 = 1

/**
 * Keeps the cards that match [criteria], then sorts them by `criteria.sort` and `criteria.direction`. The result is a
 * new list: the receiver and its cards do not change. The ties go to the id ascending, and a null key is last in both
 * directions (ADR 0024).
 */
fun List<VnListCard>.applyCriteria(criteria: VnListCriteria): List<VnListCard> = filter { it.matches(criteria) }.sortedWith(criteria.comparator())

/** The key of the release date sort, or null for no date or an unrecognised date. */
internal fun releasedSortKey(released: Released?): Long? =
    when (released) {
        null, is Released.Unrecognised -> null
        Released.Tba -> RELEASED_KEY_TBA
        is Released.YearOnly -> released.year * YEAR_FACTOR + RELEASED_KEY_YEAR_FILL
        is Released.YearAndMonth -> released.year * YEAR_FACTOR + released.month * MONTH_FACTOR + RELEASED_KEY_MONTH_FILL
        is Released.FullDate -> released.year * YEAR_FACTOR + released.month * MONTH_FACTOR + released.day
    }

/** The band 1 to 5 of the length: from the minutes when they are known, otherwise from the category. */
internal fun lengthBand(
    length: Int?,
    lengthMinutes: Int?,
): Int? =
    when {
        lengthMinutes == null -> length
        lengthMinutes < LENGTH_BAND_2_MINUTES -> LENGTH_BAND_1
        lengthMinutes < LENGTH_BAND_3_MINUTES -> 2
        lengthMinutes < LENGTH_BAND_4_MINUTES -> 3
        lengthMinutes < LENGTH_BAND_5_MINUTES -> 4
        else -> 5
    }

private fun VnListCard.matches(criteria: VnListCriteria): Boolean =
    (criteria.status == null || criteria.status.labelId in labelIds) &&
        (criteria.wishlist == null || criteria.wishlist.labelId in labelIds) &&
        (criteria.votes.isEmpty() || criteria.votes.any { it.selects(vote) }) &&
        (criteria.customLabelIds.isEmpty() || labelIds.any { it in criteria.customLabelIds })

private fun VoteSelection.selects(vote: Int?): Boolean =
    when (this) {
        VoteSelection.AnyVote -> vote != null
        VoteSelection.NoVote -> vote == null
        is VoteSelection.Range -> vote != null && vote in min..max
    }

private fun VnListCriteria.comparator(): Comparator<VnListCard> {
    val ascending = direction == SortDirection.Ascending
    return when (sort) {
        VnListSort.Id -> Comparator { a, b -> directed(ascending, a.id.number, b.id.number) }
        VnListSort.TitleRomanized -> orderBy(ascending) { it.titleKey }
        VnListSort.TitleOriginal -> orderBy(ascending) { it.originalKey }
        VnListSort.ReleaseDate -> orderBy(ascending) { it.releasedKey }
        VnListSort.Length -> lengthOrder(ascending)
        VnListSort.Popularity -> orderBy(ascending) { it.votecount }
        VnListSort.Rating -> orderBy(ascending) { it.rating }
        VnListSort.Status -> orderBy(ascending) { it.statusKey }
        VnListSort.Vote -> orderBy(ascending) { it.vote }
    }
}

private fun <T : Comparable<T>> directed(
    ascending: Boolean,
    a: T,
    b: T,
): Int = if (ascending) a.compareTo(b) else b.compareTo(a)

private fun idAscending(
    a: VnListCard,
    b: VnListCard,
): Int = a.id.number.compareTo(b.id.number)

/** Compares two possibly null values: a null is last whatever the direction, and a tie is decided by the id. */
private fun <T : Comparable<T>> compareNullable(
    ascending: Boolean,
    a: T?,
    b: T?,
): Int =
    when {
        a == null && b == null -> 0
        a == null -> 1
        b == null -> -1
        else -> directed(ascending, a, b)
    }

private fun <K : Comparable<K>> orderBy(
    ascending: Boolean,
    key: (VnListCard) -> K?,
): Comparator<VnListCard> =
    Comparator { a, b ->
        compareNullable(ascending, key(a), key(b)).takeIf { it != 0 } ?: idAscending(a, b)
    }

/** The band first, then the known minutes before the unknown ones, then the id. */
private fun lengthOrder(ascending: Boolean): Comparator<VnListCard> =
    Comparator { a, b ->
        val byBand = compareNullable(ascending, a.lengthBand, b.lengthBand)
        val byMinutes = if (byBand == 0) compareNullable(ascending, a.lengthMinutes, b.lengthMinutes) else byBand
        byMinutes.takeIf { it != 0 } ?: idAscending(a, b)
    }
