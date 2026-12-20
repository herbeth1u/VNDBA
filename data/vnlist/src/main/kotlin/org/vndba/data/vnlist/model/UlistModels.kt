package org.vndba.data.vnlist.model

import org.vndba.support.vndbmodel.DisplayTitles
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage
import org.vndba.support.vndbmodel.VnTitle
import java.time.Instant

// The models of the VNDB list. Each is built from its DTO by the rule of contracts 5.6: same members, same order, only
// the types change. No model has a serialization annotation (`L2-I16`).

data class UlistLabel(
    val id: Int,
    val isPrivate: Boolean,
    val label: String,
    val count: Int?,
)

data class UlistEntry(
    val id: VnId,
    val added: Instant,
    val lastmod: Instant,
    val voted: Instant?,
    val vote: Int?,
    val notes: String?,
    val labels: List<UlistEntryLabel>,
    val vn: UlistVn,
)

data class UlistEntryLabel(
    val id: Int,
    val label: String?,
)

data class UlistVn(
    val title: String,
    val alttitle: String?,
    val titles: List<VnTitle>,
    val olang: String?,
    val image: VnImage?,
    val released: Released?,
    val length: Int?,
    val lengthMinutes: Int?,
    val lengthVotes: Int?,
    val rating: Double?,
    val votecount: Int?,
) {
    /** The two titles to show (`API-FLD-3`). */
    val displayTitles: DisplayTitles get() = DisplayTitles.of(title, alttitle)
}

data class UlistSweepEntry(
    val id: VnId,
    val lastmod: Instant,
)
