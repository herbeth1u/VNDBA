package org.vndba.support.vndbmodel

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class VnIdTest {
    @Test
    fun parsesTheValidForms() {
        assertEquals(VnId(1), VnId.parse("v1"))
        assertEquals(VnId(17), VnId.parse("v17"))
        assertEquals(VnId(Int.MAX_VALUE), VnId.parse("v2147483647"))
    }

    @Test
    fun rejectsEveryInvalidForm() {
        val invalid =
            listOf(
                "",
                "v",
                "V17",
                "v0",
                "v017",
                "v-1",
                "v+1",
                "v1.5",
                "v 17",
                " v17",
                "v17 ",
                "17",
                "v2147483648",
                "v١٧", // Arabic-Indic digits
                "v１７", // full-width digits
            )
        invalid.forEach { assertNull("'$it' must not parse", VnId.parse(it)) }
    }

    @Test
    fun constructorRejectsZeroAndNegative() {
        listOf(0, -1, Int.MIN_VALUE).forEach { number ->
            try {
                VnId(number)
                fail("VnId($number) must be rejected")
            } catch (expected: IllegalArgumentException) {
                // expected
            }
        }
    }

    @Test
    fun toStringIsVAndTheNumber() {
        assertEquals("v17", VnId(17).toString())
    }

    @Test
    fun serializerWritesAndReadsAString() {
        assertEquals("\"v17\"", Json.encodeToString(VnId.serializer(), VnId(17)))
        assertEquals(VnId(17), Json.decodeFromString(VnId.serializer(), "\"v17\""))
    }

    @Test
    fun serializerRejectsANumberAndAnInvalidString() {
        listOf("17", "\"17\"", "\"V17\"", "\"v0\"", "null").forEach { text ->
            try {
                val decoded = Json.decodeFromString(VnId.serializer(), text)
                fail("$text must fail to decode, got $decoded")
            } catch (expected: SerializationException) {
                // expected
            }
        }
    }
}
