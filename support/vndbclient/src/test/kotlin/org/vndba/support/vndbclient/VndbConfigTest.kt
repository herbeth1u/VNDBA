package org.vndba.support.vndbclient

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class VndbConfigTest {
    @Test
    fun defaultBaseUrl() {
        assertEquals("https://api.vndb.org/kana", VndbConfig().baseUrl)
    }

    @Test
    fun rejectsBlankAndTrailingSlash() {
        listOf("", "  ", "https://api.vndb.org/kana/").forEach { url ->
            assertRejected { VndbConfig(url) }
        }
    }

    @Test
    fun fieldSetRejectsEmptyWhitespaceAndEmptyNames() {
        listOf("", " ", "id, title", "id,,title", ",id", "id,", "id\ttitle", "id\ntitle").forEach { text ->
            assertRejected { FieldSet(text) }
        }
    }

    @Test
    fun fieldSetOfJoinsWithCommas() {
        assertEquals("id,title,image.thumbnail", fieldSetOf("id", "title", "image.thumbnail").value)
        assertEquals("id", fieldSetOf("id").value)
    }

    private fun assertRejected(block: () -> Unit) {
        try {
            block()
            fail("IllegalArgumentException expected")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
    }
}
