package org.vndba.core.common

import kotlinx.serialization.json.JsonNull
import org.junit.Assert.assertEquals
import org.junit.Test

class JsonElementsTest {
    @Test
    fun eachKindOfValueKeepsItsKind() {
        assertEquals(JsonNull, jsonElementOf(null))
        assertEquals("true", jsonElementOf(true).toString())
        assertEquals("5", jsonElementOf(5).toString())
        assertEquals("\"5\"", jsonElementOf("5").toString())
        assertEquals("\"x\"", jsonElementOf(StringBuilder("x")).toString())
    }

    @Test
    fun aDoubleWithoutDecimalsBecomesAWholeNumber() {
        assertEquals("5", jsonElementOf(5.0).toString())
        assertEquals("-5", jsonElementOf(-5.0).toString())
        assertEquals("99.9", jsonElementOf(99.9).toString())
        assertEquals("1000000000000000000", jsonElementOf(1e18).toString())
        // Above what a `Long` holds.
        assertEquals("1.0E300", jsonElementOf(1e300).toString())
        assertEquals("-1.0E300", jsonElementOf(-1e300).toString())
    }

    @Test
    fun theListsAndTheMapsAreConvertedInDepth() {
        val value = mapOf("a" to listOf(1.0, null, mapOf(2 to "b")), "c" to emptyList<Any>())

        assertEquals("""{"a":[1,null,{"2":"b"}],"c":[]}""", jsonElementOf(value).toString())
    }
}
