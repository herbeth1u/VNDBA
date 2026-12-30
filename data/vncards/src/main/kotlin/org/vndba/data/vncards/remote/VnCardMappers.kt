package org.vndba.data.vncards.remote

import org.vndba.data.vncards.model.VnCard
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.nullIfBlank
import org.vndba.support.vndbmodel.toModel

internal fun VnCardDto.toModel(): VnCard =
    VnCard(
        id = id,
        title = title,
        alttitle = alttitle.nullIfBlank(),
        olang = olang?.let(Language::of),
        image = image?.toModel(),
        released = Released.parse(released),
        rating = rating,
        votecount = votecount,
        lengthMinutes = lengthMinutes,
        length = length,
    )
