package org.vndba.support.vndbclient

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class VndbAuthTest {
    private val secret = "SECRETTOKEN123"

    @Test
    fun tokenToStringIsMasked() {
        val token = VndbAuth.Token(secret)
        assertEquals("VndbAuth.Token(***)", token.toString())
        assertFalse(listOf(token).toString().contains(secret))
        assertFalse(mapOf("auth" to token).toString().contains(secret))
    }

    @Test
    fun rejectsBlankAndWhitespaceTokens() {
        listOf("", " ", "a b", "a\nb", "a\tb", " abc", "abc ", "a\r\nInjected: 1").forEach { value ->
            try {
                VndbAuth.Token(value)
                fail("'$value' must be rejected")
            } catch (expected: IllegalArgumentException) {
                // expected
            }
        }
    }

    @Test
    fun onlyVisibleAsciiCharactersAreSendable() {
        listOf("!", "~", "ABC_1", "tttt-sssss-rrrrr-qqqq-ppppp-ooooo-nnnn").forEach { value ->
            assertTrue("'$value' is sendable", VndbAuth.Token.isSendable(value))
            assertEquals(value, VndbAuth.Token(value).value)
        }
        assertFalse("an empty text is not sendable", VndbAuth.Token.isSendable(""))
        listOf("a b", "a\nb", "$secret\u0001", "$secret\u007F", "\u00E9", "$secret\u200B").forEach { value ->
            assertFalse("'$value' is not sendable", VndbAuth.Token.isSendable(value))
            val failure = runCatching { VndbAuth.Token(value) }.exceptionOrNull()
            assertTrue("expected IllegalArgumentException, got $failure", failure is IllegalArgumentException)
            assertFalse("the message holds the text", failure?.message.orEmpty().contains(value))
        }
    }

    @Test
    fun aTokenIsNotADataClass() {
        val first = VndbAuth.Token(secret)
        val second = VndbAuth.Token(secret)
        assertNotEquals(first, second) // equals is by reference
        assertTrue(first == first)
        val functionNames = VndbAuth.Token::class.java.methods.map { it.name }
        assertFalse("copy" in functionNames)
        assertFalse(functionNames.any { it.startsWith("component") })
    }

    @Test
    fun anonymousIsASingleton() {
        assertSame(VndbAuth.Anonymous, VndbAuth.Anonymous)
    }
}
