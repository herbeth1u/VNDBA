package org.vndba.data.vnlist.datastore

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import org.vndba.data.vnlist.model.CUSTOM_LABEL_MIN_ID
import org.vndba.data.vnlist.model.SortDirection
import org.vndba.data.vnlist.model.VOTE_CHIP_NUMBERS
import org.vndba.data.vnlist.model.VnListCriteria
import org.vndba.data.vnlist.model.VnListSort
import org.vndba.data.vnlist.model.VnListStatus
import org.vndba.data.vnlist.model.VoteSelection
import org.vndba.data.vnlist.model.WishlistGroup
import org.vndba.data.vnlist.model.voteChip

// A key, its type and a stored value never change: they are in the files of the users. A stored value is never the name
// of the entry: a rename in Kotlin does not change the file.

private val SORT = stringPreferencesKey("sort")
private val DIRECTION = stringPreferencesKey("direction")
private val STATUS = intPreferencesKey("status")
private val WISHLIST = intPreferencesKey("wishlist")
private val VOTES = stringSetPreferencesKey("votes")
private val CUSTOM_LABELS = stringSetPreferencesKey("custom_labels")

/** The two titles share one value: the preference "Language of titles" decides which one applies. */
private val VnListSort.storedValue: String
    get() =
        when (this) {
            VnListSort.Id -> "id"
            VnListSort.TitleRomanized, VnListSort.TitleOriginal -> "title"
            VnListSort.ReleaseDate -> "release_date"
            VnListSort.Length -> "length"
            VnListSort.Popularity -> "popularity"
            VnListSort.Rating -> "rating"
            VnListSort.Status -> "status"
            VnListSort.Vote -> "vote"
        }

private val SortDirection.storedValue: String
    get() =
        when (this) {
            SortDirection.Ascending -> "ascending"
            SortDirection.Descending -> "descending"
        }

/** The twelve vote chips of the panel by stored value. A range that is not one of them is not stored. */
private val VOTE_BY_STORED_VALUE: Map<String, VoteSelection> =
    mapOf("any" to VoteSelection.AnyVote, "none" to VoteSelection.NoVote) +
        VOTE_CHIP_NUMBERS.associate { "$it" to voteChip(it) }

/**
 * An absent key, or a value that means nothing, reads as the default of the sort and as no filter. In a set, only the
 * value that means nothing is ignored. `title` reads as `TitleRomanized`.
 */
internal fun Preferences.toVnListCriteria(): VnListCriteria {
    val default = VnListCriteria.Default
    return VnListCriteria(
        sort = VnListSort.entries.find { it.storedValue == this[SORT] } ?: default.sort,
        direction = SortDirection.entries.find { it.storedValue == this[DIRECTION] } ?: default.direction,
        status = VnListStatus.entries.find { it.labelId == this[STATUS] },
        wishlist = WishlistGroup.entries.find { it.labelId == this[WISHLIST] },
        votes = this[VOTES].orEmpty().mapNotNull { VOTE_BY_STORED_VALUE[it] }.toSet(),
        customLabelIds =
            this[CUSTOM_LABELS]
                .orEmpty()
                .mapNotNull { it.toIntOrNull() }
                .filter { it >= CUSTOM_LABEL_MIN_ID }
                .toSet(),
    )
}

/** Removes the six keys, then writes the keys of [criteria]. */
internal fun MutablePreferences.write(criteria: VnListCriteria) {
    listOf(SORT, DIRECTION, STATUS, WISHLIST, VOTES, CUSTOM_LABELS).forEach { remove(it) }
    this[SORT] = criteria.sort.storedValue
    this[DIRECTION] = criteria.direction.storedValue
    criteria.status?.let { this[STATUS] = it.labelId }
    criteria.wishlist?.let { this[WISHLIST] = it.labelId }
    val votes = VOTE_BY_STORED_VALUE.filterValues { it in criteria.votes }.keys
    if (votes.isNotEmpty()) this[VOTES] = votes
    val customLabels = criteria.customLabelIds.map { "$it" }.toSet()
    if (customLabels.isNotEmpty()) this[CUSTOM_LABELS] = customLabels
}
