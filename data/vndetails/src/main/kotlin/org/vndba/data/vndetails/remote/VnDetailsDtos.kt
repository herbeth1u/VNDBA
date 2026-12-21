package org.vndba.data.vndetails.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import org.vndba.support.vndbmodel.ImageDto
import org.vndba.support.vndbmodel.TitleDto
import org.vndba.support.vndbmodel.VnId

// The DTOs of the details of a VN, of its characters and of its releases. A member that a field set does not select
// is not here (`API-FLD-2`); every member the API may omit or null is nullable, and a list defaults to empty.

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
    val id: String,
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
    val id: String,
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

/** `relation` is a plain `String`: a value outside the five known ones decodes (`API-PIT-9`). */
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
    val image: ImageDto? = null,
)

@Serializable
internal data class VnLinksDto(
    val extlinks: List<ExtLinkDto> = emptyList(),
    val editions: List<EditionDto> = emptyList(),
)

/** `id` is a number for some sites and a string for others: a primitive, read as text by the mapping. */
@Serializable
internal data class ExtLinkDto(
    val url: String,
    val label: String? = null,
    val name: String? = null,
    val id: JsonPrimitive? = null,
)

@Serializable
internal data class EditionDto(
    val eid: Int,
    val lang: String? = null,
    val name: String,
    val official: Boolean? = null,
)

/**
 * `sex` and `gender` are lists of strings whose elements can be `null`: the positions carry the meaning (`API-PIT-2`,
 * `docs/api/dto-nullability.md`). `birthday` is a list of two integers.
 */
@Serializable
internal data class CharacterDto(
    val id: String,
    val name: String,
    val original: String? = null,
    val aliases: List<String> = emptyList(),
    val description: String? = null,
    val image: ImageDto? = null,
    val sex: List<String?> = emptyList(),
    val gender: List<String?> = emptyList(),
    val age: Int? = null,
    val birthday: List<Int>? = null,
    @SerialName("blood_type") val bloodType: String? = null,
    val height: Int? = null,
    val weight: Int? = null,
    val bust: Int? = null,
    val waist: Int? = null,
    val hips: Int? = null,
    val cup: String? = null,
    val traits: List<CharacterTraitDto> = emptyList(),
    val vns: List<CharacterVnDto> = emptyList(),
)

@Serializable
internal data class CharacterTraitDto(
    val id: String,
    val name: String,
    @SerialName("group_id") val groupId: String? = null,
    @SerialName("group_name") val groupName: String? = null,
    val spoiler: Int? = null,
    val lie: Boolean? = null,
)

@Serializable
internal data class CharacterVnDto(
    val id: VnId,
    val role: String? = null,
    val spoiler: Int? = null,
    val release: CharacterReleaseRefDto? = null,
)

@Serializable
internal data class CharacterReleaseRefDto(
    val id: String,
)

/** `resolution` is either a list of two integers or a text, hence a [JsonElement] read by the mapping. */
@Serializable
internal data class ReleaseDto(
    val id: String,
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
