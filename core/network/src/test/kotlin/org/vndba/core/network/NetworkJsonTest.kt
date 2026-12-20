package org.vndba.core.network

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.MissingFieldException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class NetworkJsonTest {
    @Serializable
    private data class Sample(
        val name: String,
        val note: String? = null,
        val count: Int = 7,
    )

    @Test
    fun ignoresUnknownKeys() {
        val decoded = NetworkJson.decodeFromString<Sample>("""{"name":"a","zzz":1,"nested":{"x":[1,2]}}""")
        assertEquals(Sample(name = "a"), decoded)
    }

    @Test
    fun acceptsAnExplicitNullForANullableMember() {
        assertNull(NetworkJson.decodeFromString<Sample>("""{"name":"a","note":null}""").note)
    }

    @Test
    fun anAbsentNullableMemberIsNull() {
        assertNull(NetworkJson.decodeFromString<Sample>("""{"name":"a"}""").note)
    }

    @Test
    fun aNullForANonNullMemberWithADefaultFallsBackToTheDefault() {
        assertEquals(7, NetworkJson.decodeFromString<Sample>("""{"name":"a","count":null}""").count)
    }

    @Test
    fun aWrongTypeIsNotCoercedAndFails() {
        // `coerceInputValues` covers an explicit null and an unknown enum value, not a string where an Int is expected
        // (errata E3).
        try {
            val decoded = NetworkJson.decodeFromString<Sample>("""{"name":"a","count":"many"}""")
            fail("a SerializationException was expected, got $decoded")
        } catch (expected: SerializationException) {
            assertEquals("JsonDecodingException", expected::class.simpleName)
        }
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Test
    fun anAbsentRequiredMemberFails() {
        try {
            val decoded = NetworkJson.decodeFromString<Sample>("""{"note":"x"}""")
            fail("MissingFieldException expected, got $decoded")
        } catch (expected: MissingFieldException) {
            assertEquals(listOf("name"), expected.missingFields)
        }
    }

    @Test
    fun doesNotEncodeDefaults() {
        assertEquals("""{"name":"a"}""", NetworkJson.encodeToString(Sample(name = "a")))
        assertEquals("""{"name":"a","count":8}""", NetworkJson.encodeToString(Sample(name = "a", count = 8)))
    }
}
