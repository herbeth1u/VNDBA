package org.vndba.data.vndetails.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.ExtLinkDto
import org.vndba.support.vndbmodel.ImageDto
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.TitleDto
import org.vndba.support.vndbmodel.VnId

// The DTOs of the details of a VN. A member that a field set does not select is not here (`API-FLD-2`); every member
// the API may omit or null is nullable, and a list defaults to empty.

@Serializable
internal data class VnSummaryDto(
    val id: VnId,
    val title: String,
    val alttitle: String? = null,
    val titles: List<TitleDto> = emptyList(),
    val olang: String? = null,
    val aliases: List<String> = emptyList(),
    val description: String? = null,
    val image: ImageDto? = null,
    val released: String? = null,
    val languages: List<String> = emptyList(),
    val platforms: List<String> = emptyList(),
    val devstatus: Int? = null,
    val length: Int? = null,
    @SerialName("length_minutes") val lengthMinutes: Int? = null,
    @SerialName("length_votes") val lengthVotes: Int? = null,
    val rating: Double? = null,
    val votecount: Int? = null,
    val average: Double? = null,
    val developers: List<DeveloperDto> = emptyList(),
)

@Serializable
internal data class DeveloperDto(
    val id: String,
    val name: String,
    val original: String? = null,
    val type: String? = null,
)

@Serializable
internal data class VnTagsDto(
    val tags: List<TagDto> = emptyList(),
)

@Serializable
internal data class TagDto(
    val id: String,
    val name: String,
    val rating: Double? = null,
    val spoiler: Int? = null,
    val lie: Boolean? = null,
    val category: String? = null,
)

@Serializable
internal data class VnScreenshotsDto(
    val screenshots: List<ScreenshotDto> = emptyList(),
)

@Serializable
internal data class ScreenshotDto(
    val id: String? = null,
    val url: String? = null,
    val thumbnail: String? = null,
    val dims: List<Int>? = null,
    @SerialName("thumbnail_dims") val thumbnailDims: List<Int>? = null,
    val sexual: Double? = null,
    val violence: Double? = null,
    val votecount: Int? = null,
    val release: ScreenshotReleaseDto? = null,
)

@Serializable
internal data class ScreenshotReleaseDto(
    val id: ReleaseId,
    val title: String? = null,
)

@Serializable
internal data class VnStaffDto(
    val staff: List<StaffEntryDto> = emptyList(),
    val va: List<VoiceActorDto> = emptyList(),
)

@Serializable
internal data class StaffEntryDto(
    val id: String,
    val aid: Int? = null,
    val eid: Int? = null,
    val name: String? = null,
    val original: String? = null,
    val role: String? = null,
    val note: String? = null,
)

@Serializable
internal data class VoiceActorDto(
    val note: String? = null,
    val character: VoiceActorCharacterDto? = null,
    val staff: VoiceActorStaffDto? = null,
)

@Serializable
internal data class VoiceActorCharacterDto(
    val id: CharacterId,
    val name: String? = null,
    val original: String? = null,
    val image: ImageDto? = null,
)

@Serializable
internal data class VoiceActorStaffDto(
    val id: String,
    val aid: Int? = null,
    val name: String? = null,
    val original: String? = null,
)

@Serializable
internal data class VnRelationsDto(
    val relations: List<RelationDto> = emptyList(),
)

/** `relation` is a plain `String`: a value outside the known ones decodes (`API-PIT-9`). */
@Serializable
internal data class RelationDto(
    val id: VnId,
    val title: String,
    val alttitle: String? = null,
    val relation: String,
    @SerialName("relation_official") val relationOfficial: Boolean? = null,
    val released: String? = null,
    val rating: Double? = null,
    val olang: String? = null,
    val devstatus: Int? = null,
    val length: Int? = null,
    @SerialName("length_minutes") val lengthMinutes: Int? = null,
    val image: ImageDto? = null,
)

@Serializable
internal data class VnLinksDto(
    val extlinks: List<ExtLinkDto> = emptyList(),
    val editions: List<EditionDto> = emptyList(),
)

@Serializable
internal data class EditionDto(
    val eid: Int,
    val lang: String? = null,
    val name: String,
    val official: Boolean? = null,
)

/** A visual novel of a character or of a release. [va] is selected for a character only. */
@Serializable
internal data class LinkedVnDto(
    val id: VnId,
    val title: String,
    val alttitle: String? = null,
    val released: String? = null,
    val length: Int? = null,
    @SerialName("length_minutes") val lengthMinutes: Int? = null,
    val image: ImageDto? = null,
    val va: List<VoiceActorDto> = emptyList(),
)
