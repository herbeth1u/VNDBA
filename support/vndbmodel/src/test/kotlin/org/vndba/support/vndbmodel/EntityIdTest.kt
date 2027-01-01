package org.vndba.support.vndbmodel

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class EntityIdTest {
    @Test
    fun theTextsOfTheIdentifiers() {
        assertTexts("c", CharacterId(17), CharacterId.serializer(), ::CharacterId, CharacterId::parse)
        assertTexts("r", ReleaseId(17), ReleaseId.serializer(), ::ReleaseId, ReleaseId::parse)
    }

    private fun <T : Any> assertTexts(
        letter: String,
        seventeen: T,
        serializer: KSerializer<T>,
        create: (Int) -> T,
        parse: (String) -> T?,
    ) {
        assertEquals("${letter}17", seventeen.toString())
        assertEquals(seventeen, parse("${letter}17"))
        assertEquals("\"${letter}17\"", Json.encodeToString(serializer, seventeen))
        assertEquals(seventeen, Json.decodeFromString(serializer, "\"${letter}17\""))

        val invalid = listOf("${letter.uppercase()}17", "${letter}0", "${letter}017", "v17", letter, "", "${letter}2147483648")
        invalid.forEach { text ->
            assertNull("'$text' must not parse", parse(text))
            assertThrows(text, SerializationException::class.java) { Json.decodeFromString(serializer, "\"$text\"") }
        }
        listOf("17", "null").forEach { json ->
            assertThrows(json, SerializationException::class.java) { Json.decodeFromString(serializer, json) }
        }
        listOf(0, -1).forEach { number ->
            assertThrows("$number", IllegalArgumentException::class.java) { create(number) }
        }
    }
}
