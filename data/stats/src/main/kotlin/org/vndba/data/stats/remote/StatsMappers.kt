package org.vndba.data.stats.remote

import org.vndba.data.stats.model.Stats

internal fun StatsDto.toModel(): Stats =
    Stats(
        vn = vn,
        chars = chars,
        producers = producers,
        releases = releases,
        staff = staff,
        tags = tags,
        traits = traits,
    )
