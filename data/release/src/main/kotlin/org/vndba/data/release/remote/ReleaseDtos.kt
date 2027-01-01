package org.vndba.data.release.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import org.vndba.support.vndbmodel.ExtLinkDto
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId

// The DTOs of a release. A member that the field set does not select is not here (`API-FLD-2`); every member the API
// may omit or null is nullable, and a list defaults to empty.

/** `resolution` is either a list of two integers or a text, hence a [JsonElement] read by the mapping. */
@Serializable
internal data class ReleaseDto(
    val id: ReleaseId,
    val title: String,
    val alttitle: String? = null,
    val languages: List<ReleaseLanguageDto> = emptyList(),
    val platforms: List<String> = emptyList(),
    val media: List<ReleaseMediumDto> = emptyList(),
    val released: String? = null,
    val minage: Int? = null,
    val patch: Boolean? = null,
    val freeware: Boolean? = null,
    val uncensored: Boolean? = null,
    val official: Boolean? = null,
    @SerialName("has_ero") val hasEro: Boolean? = null,
    val voiced: Int? = null,
    val resolution: JsonElement? = null,
    val engine: String? = null,
    val gtin: String? = null,
    val catalog: String? = null,
    val notes: String? = null,
    val vns: List<ReleaseVnDto> = emptyList(),
    val producers: List<ReleaseProducerDto> = emptyList(),
    val extlinks: List<ExtLinkDto> = emptyList(),
    val images: List<ReleaseImageDto> = emptyList(),
)

@Serializable
internal data class ReleaseLanguageDto(
    val lang: String,
    val title: String? = null,
    val latin: String? = null,
    val mtl: Boolean? = null,
    val main: Boolean? = null,
)

@Serializable
internal data class ReleaseMediumDto(
    val medium: String,
    val qty: Int? = null,
)

@Serializable
internal data class ReleaseVnDto(
    val id: VnId,
    val rtype: String? = null,
)

@Serializable
internal data class ReleaseProducerDto(
    val id: String,
    val name: String? = null,
    val original: String? = null,
    val developer: Boolean? = null,
    val publisher: Boolean? = null,
)

/** The members of an image and, beside them, what it is an image of. */
@Serializable
internal data class ReleaseImageDto(
    val id: String? = null,
    val url: String? = null,
    val thumbnail: String? = null,
    val dims: List<Int>? = null,
    @SerialName("thumbnail_dims") val thumbnailDims: List<Int>? = null,
    val sexual: Double? = null,
    val violence: Double? = null,
    val votecount: Int? = null,
    val type: String? = null,
    val photo: Boolean? = null,
    val vn: VnId? = null,
    val languages: List<String> = emptyList(),
)
