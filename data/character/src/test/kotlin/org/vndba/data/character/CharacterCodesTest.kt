package org.vndba.data.character

import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.data.character.model.BloodType
import org.vndba.data.character.model.CharacterGender
import org.vndba.data.character.model.CharacterRole
import org.vndba.data.character.model.CharacterSex
import org.vndba.data.character.remote.CharacterDto
import org.vndba.data.character.remote.toModel
import org.vndba.support.vndbmodel.CharacterId

class CharacterCodesTest {
    private fun <C, T> check(
        of: (C) -> T,
        known: List<T>,
        unknown: Pair<C, T>,
        expected: Map<C, T>,
    ) {
        assertEquals(expected.values.toList(), known)
        for ((code, value) in expected) assertEquals(value, of(code))
        assertEquals(unknown.second, of(unknown.first))
    }

    @Test
    fun everyCodeIsFoundAndAnUnknownOneIsKept() {
        check(
            CharacterRole::of,
            CharacterRole.Known.entries,
            "zzz" to CharacterRole.Unrecognised("zzz"),
            mapOf(
                "main" to CharacterRole.Known.Protagonist,
                "primary" to CharacterRole.Known.Main,
                "side" to CharacterRole.Known.Side,
                "appears" to CharacterRole.Known.Appears,
            ),
        )
        check(
            CharacterSex::of,
            CharacterSex.Known.entries,
            "zzz" to CharacterSex.Unrecognised("zzz"),
            mapOf(
                "m" to CharacterSex.Known.Male,
                "f" to CharacterSex.Known.Female,
                "b" to CharacterSex.Known.Both,
                "n" to CharacterSex.Known.Sexless,
            ),
        )
        check(
            CharacterGender::of,
            CharacterGender.Known.entries,
            "zzz" to CharacterGender.Unrecognised("zzz"),
            mapOf(
                "m" to CharacterGender.Known.Male,
                "f" to CharacterGender.Known.Female,
                "o" to CharacterGender.Known.NonBinary,
                "a" to CharacterGender.Known.Ambiguous,
            ),
        )
        check(
            BloodType::of,
            BloodType.Known.entries,
            "zzz" to BloodType.Unrecognised("zzz"),
            mapOf(
                "a" to BloodType.Known.A,
                "b" to BloodType.Known.B,
                "ab" to BloodType.Known.Ab,
                "o" to BloodType.Known.O,
            ),
        )

        val sex = CharacterDto(id = CharacterId(1), name = "N", sex = listOf(null, "b")).toModel().sex
        assertEquals(listOf(null, CharacterSex.Known.Both), sex)
    }
}
