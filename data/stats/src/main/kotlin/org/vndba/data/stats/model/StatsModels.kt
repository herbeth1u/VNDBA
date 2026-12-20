// The models of a module live in the file `<Module>Models.kt` (contracts, 5.6), whatever their number: this module has
// one model today, so the file name does not match it.
@file:Suppress("MatchingDeclarationName")

package org.vndba.data.stats.model

/** The seven global counters of VNDB. A counter that the API does not send is null (`API-PIT-30`). */
data class Stats(
    val vn: Int?,
    val chars: Int?,
    val producers: Int?,
    val releases: Int?,
    val staff: Int?,
    val tags: Int?,
    val traits: Int?,
)
