package org.vndba.data.release.model

import org.vndba.support.vndbmodel.ExtLink
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId

// The models of a release. Each is built from its DTO by the rule of contracts 5.6 of lot L2: same members, same
// order, only the types change. No model has a serialization annotation (`L2-I16`).

data class Resolution(
    val width: Int,
    val height: Int,
)

data class VnRelease(
    val id: String,
    val title: String,
    val alttitle: String?,
    val languages: List<ReleaseLanguage>,
    val platforms: List<Platform>,
    val media: List<ReleaseMedium>,
    val released: Released?,
    val minage: Int?,
    val patch: Boolean?,
    val freeware: Boolean?,
    val uncensored: Boolean?,
    val official: Boolean?,
    val hasEro: Boolean?,
    val voiced: Voicing?,
    val resolution: Resolution?,
    val engine: String?,
    val gtin: String?,
    val catalog: String?,
    val notes: String?,
    val vns: List<ReleaseVn>,
    val producers: List<ReleaseProducer>,
    val extlinks: List<ExtLink>,
)

data class ReleaseLanguage(
    val lang: Language,
    val title: String?,
    val latin: String?,
    val mtl: Boolean?,
    val main: Boolean?,
)

data class ReleaseMedium(
    val medium: Medium,
    val qty: Int?,
)

data class ReleaseVn(
    val id: VnId,
    val rtype: ReleaseType?,
)

data class ReleaseProducer(
    val id: String,
    val name: String?,
    val original: String?,
    val developer: Boolean?,
    val publisher: Boolean?,
)
