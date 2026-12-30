package org.vndba.feature.vnlist

import org.vndba.data.vnlist.model.VnListCard
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage
import java.time.Instant

/** An entry of the list with nothing but an id and a title, unless the test says more. */
@Suppress("LongParameterList") // A test names only the properties it is about.
internal fun listCard(
    id: Int,
    title: String = "VN $id",
    alttitle: String? = null,
    image: VnImage? = null,
    released: Released? = null,
    length: Int? = null,
    rating: Double? = null,
    votecount: Int? = null,
    vote: Int? = null,
    notes: String? = null,
    labelIds: List<Int> = emptyList(),
) = VnListCard(
    id = VnId(id),
    title = title,
    alttitle = alttitle,
    olang = null,
    image = image,
    released = released,
    length = length,
    lengthMinutes = null,
    lengthVotes = null,
    rating = rating,
    votecount = votecount,
    vote = vote,
    voted = null,
    added = Instant.EPOCH,
    lastmod = Instant.EPOCH,
    notes = notes,
    labels = labelIds.sorted().map(LabelId::of),
)
