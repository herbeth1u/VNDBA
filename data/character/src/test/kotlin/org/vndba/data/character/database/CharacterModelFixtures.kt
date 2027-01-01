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

// Models for the tests of the records: every property filled, every nullable property null, every list empty.

internal fun fullImage(seed: Int = 1) =
    VnImage(
        id = "cv$seed",
        url = "https://example.invalid/i/$seed.jpg",
        thumbnail = "https://example.invalid/t/$seed.jpg",
        size = ImageSize(800, 600),
        thumbnailSize = ImageSize(256, 192),
        sexual = 0.5,
        violence = 1.0,
        votecount = 7,
    )

internal fun fullCharacter() =
    VnCharacter(
        id = CharacterId(1),
        name = "Nagisa",
        original = "渚",
        aliases = listOf("Nagi"),
        description = "A character.",
        image = fullImage(),
        sex = listOf(null, CharacterSex.Known.Female),
        gender = listOf(CharacterGender.Known.Female),
        age = 17,
        birthday = Birthday(12, 24),
        bloodType = BloodType.Known.A,
        height = 150,
        weight = 45,
        bust = 80,
        waist = 55,
        hips = 82,
        cup = "b",
        traits = listOf(CharacterTrait("i1", "Shy", "g1", "Personality", Spoiler.Known.None, lie = false, sexual = true)),
        vns = listOf(CharacterVn(VnId(4), CharacterRole.Known.Protagonist, Spoiler.Unrecognised(9), CharacterReleaseRef(ReleaseId(1)))),
    )

internal fun nullCharacter() =
    VnCharacter(
        id = CharacterId(1),
        name = "Nagisa",
        original = null,
        aliases = emptyList(),
        description = null,
        image = null,
        sex = emptyList(),
        gender = emptyList(),
        age = null,
        birthday = null,
        bloodType = null,
        height = null,
        weight = null,
        bust = null,
        waist = null,
        hips = null,
        cup = null,
        traits = listOf(CharacterTrait("i1", "Shy", null, null, null, null, null)),
        vns = listOf(CharacterVn(VnId(4), null, null, null)),
    )
