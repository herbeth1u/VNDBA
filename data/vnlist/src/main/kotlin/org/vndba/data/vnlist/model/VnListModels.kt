package org.vndba.data.vnlist.model

import org.vndba.support.vndbmodel.DisplayTitles
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage
import org.vndba.support.vndbmodel.lengthBand
import org.vndba.support.vndbmodel.nullIfBlank
import java.time.Instant

/** The status labels are the ids 1 to 4 (`API-PIT-26`). */
private const val STATUS_LABEL_MIN_ID = 1
private const val STATUS_LABEL_MAX_ID = 4

/**
 * One entry of the list as the list screen shows and sorts it. The derived keys are computed once, when the card is
 * built, and are not constructor members: two cards built from the same values are equal.
 */
data class VnListCard(
    val id: VnId,
    val title: String,
    val alttitle: String?,
    val olang: String?,
    val image: VnImage?,
    val released: Released?,
    val length: Int?,
    val lengthMinutes: Int?,
    val lengthVotes: Int?,
    val rating: Double?,
    val votecount: Int?,
    val vote: Int?,
    val voted: Instant?,
    val added: Instant,
    val lastmod: Instant,
    val notes: String?,
    val labelIds: List<Int>,
) {
    val displayTitles: DisplayTitles get() = DisplayTitles.of(title, alttitle)

    internal val titleKey: String = normaliseKey(title)
    internal val alternateKey: String? = alttitle.nullIfBlank()?.let(::normaliseKey)
    internal val originalKey: String = alternateKey ?: titleKey
    internal val releasedKey: Long? = releasedSortKey(released)

    /** The band 1 to 5 of the length, or null when it is unknown. */
    val lengthBand: Int? = lengthBand(length, lengthMinutes)

    /** The lowest label id among 1 to 4, or null for an entry without a status. */
    val statusKey: Int? = labelIds.filter { it in STATUS_LABEL_MIN_ID..STATUS_LABEL_MAX_ID }.minOrNull()
}

/** What the user wrote about one VN of the list. [vote] is raw, from 10 to 100. */
data class VnListEntry(
    val vote: Int?,
    val notes: String?,
    val labelIds: List<Int>,
)

/** A label with the number of entries that carry it, computed from the local rows (ARCH-DATA-12). */
data class VnLabel(
    val id: Int,
    val isPrivate: Boolean,
    val label: String,
    val count: Int,
)
