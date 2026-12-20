package org.vndba.data.vnlist.remote

import org.vndba.data.vnlist.model.UlistEntry
import org.vndba.data.vnlist.model.UlistEntryLabel
import org.vndba.data.vnlist.model.UlistLabel
import org.vndba.data.vnlist.model.UlistSweepEntry
import org.vndba.data.vnlist.model.UlistVn
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.nullIfBlank
import org.vndba.support.vndbmodel.toModel
import java.time.Instant

internal fun UlistLabelDto.toModel(): UlistLabel =
    UlistLabel(id = id, isPrivate = isPrivate, label = label, count = count)

internal fun UlistEntryDto.toModel(): UlistEntry =
    UlistEntry(
        id = id,
        added = Instant.ofEpochSecond(added),
        lastmod = Instant.ofEpochSecond(lastmod),
        voted = voted?.let { Instant.ofEpochSecond(it) },
        vote = vote,
        notes = notes,
        labels = labels.map { it.toModel() },
        vn = vn.toModel(),
    )

internal fun UlistEntryLabelDto.toModel(): UlistEntryLabel = UlistEntryLabel(id = id, label = label)

internal fun UlistVnDto.toModel(): UlistVn =
    UlistVn(
        title = title,
        alttitle = alttitle.nullIfBlank(),
        titles = titles.map { it.toModel() },
        olang = olang,
        image = image?.toModel(),
        released = Released.parse(released),
        length = length,
        lengthMinutes = lengthMinutes,
        lengthVotes = lengthVotes,
        rating = rating,
        votecount = votecount,
    )

internal fun UlistSweepDto.toModel(): UlistSweepEntry =
    UlistSweepEntry(id = id, lastmod = Instant.ofEpochSecond(lastmod))
