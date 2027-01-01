package org.vndba.data.character.database

import kotlinx.serialization.Serializable

// The database models of a character (ARCH-DATA-16): one record per model class, with the same properties in the same
// order and no default value. An identifier is its number and `Released` its canonical text (`toRaw()`). A record that
// gains, loses, renames or retypes a property changes the layout hash of every kind that contains it, with nothing to
// raise by hand (`CharacterBlobCodec.layoutHash`).

@Serializable
internal data class ImageSizeRecord(
    val width: Int,
    val height: Int,
)

@Serializable
internal data class VnImageRecord(
    val id: String?,
    val url: String?,
    val thumbnail: String?,
    val size: ImageSizeRecord?,
    val thumbnailSize: ImageSizeRecord?,
    val sexual: Double?,
    val violence: Double?,
    val votecount: Int?,
)

@Serializable
internal data class BirthdayRecord(
    val month: Int,
    val day: Int,
)

@Serializable
internal data class VnCharacterRecord(
    val id: Int,
    val name: String,
    val original: String?,
    val aliases: List<String>,
    val description: String?,
    val image: VnImageRecord?,
    val sex: List<String?>,
    val gender: List<String?>,
    val age: Int?,
    val birthday: BirthdayRecord?,
    val bloodType: String?,
    val height: Int?,
    val weight: Int?,
    val bust: Int?,
    val waist: Int?,
    val hips: Int?,
    val cup: String?,
    val traits: List<CharacterTraitRecord>,
    val vns: List<CharacterVnRecord>,
)

@Serializable
internal data class CharacterTraitRecord(
    val id: String,
    val name: String,
    val groupId: String?,
    val groupName: String?,
    val spoiler: Int?,
    val lie: Boolean?,
    val sexual: Boolean?,
)

@Serializable
internal data class CharacterVnRecord(
    val id: Int,
    val role: String?,
    val spoiler: Int?,
    val release: CharacterReleaseRefRecord?,
)

@Serializable
internal data class CharacterReleaseRefRecord(
    val id: Int,
)
