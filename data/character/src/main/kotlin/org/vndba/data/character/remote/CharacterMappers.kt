package org.vndba.data.character.remote

import org.vndba.data.character.model.Birthday
import org.vndba.data.character.model.BloodType
import org.vndba.data.character.model.CharacterGender
import org.vndba.data.character.model.CharacterReleaseRef
import org.vndba.data.character.model.CharacterRole
import org.vndba.data.character.model.CharacterSex
import org.vndba.data.character.model.CharacterTrait
import org.vndba.data.character.model.CharacterVn
import org.vndba.data.character.model.VnCharacter
import org.vndba.support.vndbmodel.Spoiler
import org.vndba.support.vndbmodel.toModel

private const val PAIR_SIZE = 2

internal fun CharacterDto.toModel(): VnCharacter =
    VnCharacter(
        id = id,
        name = name,
        original = original,
        aliases = aliases,
        description = description,
        image = image?.toModel(),
        sex = sex.map { it?.let(CharacterSex::of) },
        gender = gender.map { it?.let(CharacterGender::of) },
        age = age,
        birthday = birthdayOf(birthday),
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

internal fun CharacterTraitDto.toModel(): CharacterTrait =
    CharacterTrait(
        id = id,
        name = name,
        groupId = groupId,
        groupName = groupName,
        spoiler = spoiler?.let(Spoiler::of),
        lie = lie,
        sexual = sexual,
    )

internal fun CharacterVnDto.toModel(): CharacterVn =
    CharacterVn(
        id = id,
        role = role?.let(CharacterRole::of),
        spoiler = spoiler?.let(Spoiler::of),
        release = release?.toModel(),
    )

internal fun CharacterReleaseRefDto.toModel(): CharacterReleaseRef = CharacterReleaseRef(id = id)

/** Exactly two elements give the month and the day; any other value gives null. They are kept as they are. */
private fun birthdayOf(list: List<Int>?): Birthday? =
    if (list != null && list.size == PAIR_SIZE) Birthday(month = list[0], day = list[1]) else null
