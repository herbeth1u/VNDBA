package org.vndba.data.character.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.ImageDto
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId

// The DTOs of a character. A member that the field set does not select is not here (`API-FLD-2`); every member the API
// may omit or null is nullable, and a list defaults to empty.

/**
 * `sex` and `gender` are lists of strings whose elements can be `null`: the positions carry the meaning (`API-PIT-2`,
 * `docs/api/dto-nullability.md`). `birthday` is a list of two integers.
 */
@Serializable
internal data class CharacterDto(
    val id: CharacterId,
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
    val sexual: Boolean? = null,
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
    val id: ReleaseId,
)
