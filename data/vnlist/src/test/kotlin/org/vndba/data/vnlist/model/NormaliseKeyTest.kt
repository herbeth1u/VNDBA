package org.vndba.data.vnlist.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class NormaliseKeyTest {
    @Test
    fun caseAndDiacriticsAreIgnored() {
        assertEquals("eclair", normaliseKey("ECLAIR"))
        assertEquals("e", normaliseKey("É"))
        assertEquals("e", normaliseKey("é"))
        assertEquals("u", normaliseKey("ü"))
    }

    @Test
    fun aKanaKeepsItsDakuten() {
        assertEquals("ガ", normaliseKey("ガ"))
        assertNotEquals(normaliseKey("カ"), normaliseKey("ガ"))
    }

    @Test
    fun aDecomposedInputEqualsTheBaseLetter() {
        assertEquals("e", normaliseKey("é"))
    }

    @Test
    fun anEmptyStringStaysEmpty() {
        assertEquals("", normaliseKey(""))
    }

    @Test
    fun aStringWithNothingToChangeIsEqual() {
        assertEquals("plain text 123", normaliseKey("plain text 123"))
    }
}
