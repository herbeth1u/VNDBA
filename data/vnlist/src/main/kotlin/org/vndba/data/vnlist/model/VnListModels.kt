package org.vndba.data.vnlist.model

import org.vndba.support.vndbmodel.DisplayTitles
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.LengthBand
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage
import org.vndba.support.vndbmodel.nullIfBlank
import java.time.Instant

/**
 * One entry of the list as the list screen shows and sorts it. The derived keys are computed once, when the card is
 * built, and are not constructor members: two cards built from the same values are equal.
 */
data class VnListCard(
    val id: VnId,
    val title: String,
    val alttitle: String?,
    val olang: Language?,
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
    val labels: List<LabelId>,
) {
    val displayTitles: DisplayTitles get() = DisplayTitles.of(title, alttitle)

    internal val titleKey: String = normaliseKey(title)
    internal val alternateKey: String? = alttitle.nullIfBlank()?.let(::normaliseKey)
    internal val originalKey: String = alternateKey ?: titleKey
    internal val releasedKey: Long? = releasedSortKey(released)

    val lengthBand: LengthBand? = LengthBand.of(length, lengthMinutes)

    /** The first status that the entry has, or null for an entry without one. */
    val status: VnListStatus? = VnListStatus.entries.find { it.label in labels }
}

/** What the user wrote about one VN of the list. [vote] is raw, from 10 to 100. */
data class VnListEntry(
    val vote: Int?,
    val notes: String?,
    val labels: List<LabelId>,
)

/** A label with the number of entries that carry it, computed from the local rows (ARCH-DATA-12). */
data class VnLabel(
    val id: LabelId,
    val isPrivate: Boolean,
    val label: String,
    val count: Int,
)
