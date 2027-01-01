package org.vndba.data.character.model

import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.Spoiler
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage

// The models of a character. Each is built from its DTO by the rule of contracts 5.6 of lot L2: same members, same
// order, only the types change. No model has a serialization annotation (`L2-I16`).

data class Birthday(
    val month: Int,
    val day: Int,
)

data class VnCharacter(
    val id: CharacterId,
    val name: String,
    val original: String?,
    val aliases: List<String>,
    val description: String?,
    val image: VnImage?,
    // An element can be null and its position carries the meaning (`API-PIT-2`): `[null, "b"]` is not `["b"]`.
    val sex: List<CharacterSex?>,
    val gender: List<CharacterGender?>,
    val age: Int?,
    val birthday: Birthday?,
    val bloodType: BloodType?,
    val height: Int?,
    val weight: Int?,
    val bust: Int?,
    val waist: Int?,
    val hips: Int?,
    val cup: String?,
    val traits: List<CharacterTrait>,
    val vns: List<CharacterVn>,
)

data class CharacterTrait(
    val id: String,
    val name: String,
    val groupId: String?,
    val groupName: String?,
    val spoiler: Spoiler?,
    val lie: Boolean?,
    val sexual: Boolean?,
)

data class CharacterVn(
    val id: VnId,
    val role: CharacterRole?,
    val spoiler: Spoiler?,
    val release: CharacterReleaseRef?,
)

data class CharacterReleaseRef(
    val id: ReleaseId,
)
