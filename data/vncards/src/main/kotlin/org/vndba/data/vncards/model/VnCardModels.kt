// The models of a module live in the file `<Module>Models.kt` (contracts, 5.6), whatever their number: this module has
// one model today, so the file name does not match it.
@file:Suppress("MatchingDeclarationName")

package org.vndba.data.vncards.model

import org.vndba.support.vndbmodel.DisplayTitles
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.LengthBand
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage

/** A VN as Search and the rankings show it. */
data class VnCard(
    val id: VnId,
    val title: String,
    val alttitle: String?,
    val olang: Language?,
    val image: VnImage?,
    val released: Released?,
    val rating: Double?,
    val votecount: Int?,
    val lengthMinutes: Int?,
    val length: Int?,
) {
    /** The two titles to show (`API-FLD-3`). */
    val displayTitles: DisplayTitles get() = DisplayTitles.of(title, alttitle)

    val lengthBand: LengthBand? get() = LengthBand.of(length, lengthMinutes)
}
