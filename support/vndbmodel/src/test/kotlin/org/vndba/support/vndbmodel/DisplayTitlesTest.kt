package org.vndba.support.vndbmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DisplayTitlesTest {
    @Test
    fun romanizedIsTheTitle() {
        assertEquals("Clannad", DisplayTitles.of("Clannad", "CLANNAD -クラナド-").romanized)
    }

    @Test
    fun originalIsTheAlttitle() {
        assertEquals("CLANNAD -クラナド-", DisplayTitles.of("Clannad", "CLANNAD -クラナド-").original)
    }

    @Test
    fun nullAlttitleFallsBackToTheTitle() {
        assertEquals("Clannad", DisplayTitles.of("Clannad", null).original)
    }

    @Test
    fun blankAlttitleFallsBackToTheTitle() {
        assertEquals("Clannad", DisplayTitles.of("Clannad", "  ").original)
        assertEquals("Clannad", DisplayTitles.of("Clannad", "").original)
    }

    @Test
    fun nullIfBlankHandlesNullEmptyAndSpaces() {
        assertNull(null.nullIfBlank())
        assertNull("".nullIfBlank())
        assertNull("  \t".nullIfBlank())
        assertEquals(" a ", " a ".nullIfBlank())
    }
}
