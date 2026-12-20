package org.vndba.data.stats.remote

import kotlinx.serialization.Serializable

/** The body of `GET /stats`: the global counts of the database, not statistics of the user (`API-PIT-30`). */
@Serializable
internal data class StatsDto(
    val vn: Int? = null,
    val chars: Int? = null,
    val producers: Int? = null,
    val releases: Int? = null,
    val staff: Int? = null,
    val tags: Int? = null,
    val traits: Int? = null,
)
