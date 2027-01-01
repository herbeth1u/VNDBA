@file:Suppress("TooManyFunctions") // Two conversions for each record: the list is the contract.

package org.vndba.data.character.database

import org.vndba.data.character.model.Birthday
import org.vndba.data.character.model.BloodType
import org.vndba.data.character.model.CharacterGender
import org.vndba.data.character.model.CharacterReleaseRef
import org.vndba.data.character.model.CharacterRole
import org.vndba.data.character.model.CharacterSex
import org.vndba.data.character.model.CharacterTrait
import org.vndba.data.character.model.CharacterVn
import org.vndba.data.character.model.VnCharacter
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.Spoiler
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage

// Model <-> record, for the classes of `CharacterRecords.kt`. Same members, same order. An identifier goes through
// its number (`VnId(number)` checks it, and an invalid number makes the row corrupt).

internal fun ImageSize.toRecord() = ImageSizeRecord(width, height)

internal fun ImageSizeRecord.toModel() = ImageSize(width, height)

internal fun VnImage.toRecord() =
    VnImageRecord(id, url, thumbnail, size?.toRecord(), thumbnailSize?.toRecord(), sexual, violence, votecount)

internal fun VnImageRecord.toModel() =
    VnImage(id, url, thumbnail, size?.toModel(), thumbnailSize?.toModel(), sexual, violence, votecount)

internal fun Birthday.toRecord() = BirthdayRecord(month, day)

internal fun BirthdayRecord.toModel() = Birthday(month, day)

internal fun VnCharacter.toRecord() =
    VnCharacterRecord(
        id = id.number,
        name = name,
        original = original,
        aliases = aliases,
        description = description,
        image = image?.toRecord(),
        sex = sex.map { it?.code },
        gender = gender.map { it?.code },
        age = age,
        birthday = birthday?.toRecord(),
        bloodType = bloodType?.code,
        height = height,
        weight = weight,
        bust = bust,
        waist = waist,
        hips = hips,
        cup = cup,
        traits = traits.map { it.toRecord() },
        vns = vns.map { it.toRecord() },
    )

internal fun VnCharacterRecord.toModel() =
    VnCharacter(
        id = CharacterId(id),
        name = name,
        original = original,
        aliases = aliases,
        description = description,
        image = image?.toModel(),
        sex = sex.map { it?.let(CharacterSex::of) },
        gender = gender.map { it?.let(CharacterGender::of) },
        age = age,
        birthday = birthday?.toModel(),
        bloodType = bloodType?.let(BloodType::of),
        height = height,
        weight = weight,
        bust = bust,
        waist = waist,
        hips = hips,
        cup = cup,
        traits = traits.map { it.toModel() },
        vns = vns.map { it.toModel() },
    )

internal fun CharacterTrait.toRecord() = CharacterTraitRecord(id, name, groupId, groupName, spoiler?.code, lie, sexual)

internal fun CharacterTraitRecord.toModel() =
    CharacterTrait(id, name, groupId, groupName, spoiler?.let(Spoiler::of), lie, sexual)

internal fun CharacterVn.toRecord() = CharacterVnRecord(id.number, role?.code, spoiler?.code, release?.toRecord())

internal fun CharacterVnRecord.toModel() =
    CharacterVn(VnId(id), role?.let(CharacterRole::of), spoiler?.let(Spoiler::of), release?.toModel())

internal fun CharacterReleaseRef.toRecord() = CharacterReleaseRefRecord(id.number)

internal fun CharacterReleaseRefRecord.toModel() = CharacterReleaseRef(ReleaseId(id))
