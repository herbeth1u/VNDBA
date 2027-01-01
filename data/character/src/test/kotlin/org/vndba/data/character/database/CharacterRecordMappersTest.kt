package org.vndba.data.character.database

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.data.character.model.VnCharacter
import org.vndba.support.vndbmodel.CharacterId

/**
 * `L3-I13`: model, record and JSON text lose nothing. The records are encoded and decoded as JSON text between the two
 * conversions, as the DataSource does.
 */
class CharacterRecordMappersTest {
    private fun <R, T> roundTrip(
        model: T,
        serializer: KSerializer<R>,
        toRecord: (T) -> R,
        toModel: (R) -> T,
    ): T {
        val text = Json.encodeToString(serializer, toRecord(model))
        return toModel(Json.decodeFromString(serializer, text))
    }

    private fun characters(model: List<VnCharacter>) = roundTrip(model, ListSerializer(VnCharacterRecord.serializer()), { list -> list.map { it.toRecord() } }, { list -> list.map { it.toModel() } })

    @Test
    fun aFilledCharacterRoundTrips() {
        assertEquals(listOf(fullCharacter(), fullCharacter().copy(id = CharacterId(2))), characters(listOf(fullCharacter(), fullCharacter().copy(id = CharacterId(2)))))
    }

    @Test
    fun aCharacterWithEveryNullablePropertyNullRoundTrips() {
        assertEquals(listOf(nullCharacter()), characters(listOf(nullCharacter())))
    }

    @Test
    fun anEmptyListOfCharactersRoundTrips() {
        assertEquals(emptyList<VnCharacter>(), characters(emptyList()))
    }
}
