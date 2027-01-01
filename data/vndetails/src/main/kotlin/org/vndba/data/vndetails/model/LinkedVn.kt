package org.vndba.data.vndetails.model

import org.vndba.support.vndbmodel.DisplayTitles
import org.vndba.support.vndbmodel.LengthBand
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage

/** A visual novel of a character or of a release: what its card shows. */
data class LinkedVn(
    val id: VnId,
    val title: String,
    val alttitle: String?,
    val released: Released?,
    val length: Int?,
    val lengthMinutes: Int?,
    val image: VnImage?,
) {
    /** The two titles to show (`API-FLD-3`). */
    val displayTitles: DisplayTitles = DisplayTitles.of(title, alttitle)

    val lengthBand: LengthBand? = LengthBand.of(length, lengthMinutes)
}

/** One person who voices the character in the visual novel [vnId]. */
data class CharacterVoice(
    val vnId: VnId,
    val name: String?,
    val original: String?,
    val note: String?,
)

/** The visual novels of a character, and who voices it in each of them. */
data class CharacterVns(
    val visualNovels: List<LinkedVn>,
    val voices: List<CharacterVoice>,
)
