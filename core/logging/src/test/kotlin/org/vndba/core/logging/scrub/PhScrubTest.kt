package org.vndba.core.logging.scrub

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PhScrubTest {
    @Test
    fun theCorpusIsMasked() {
        ScrubCorpus.pairs.forEach { (input, expected) ->
            assertEquals("input '$input'", expected, PhScrub.message(input, ScrubCorpus.MAX_CHARS))
        }
        assertNull(PhScrub.message(null, ScrubCorpus.MAX_CHARS))
    }

    @Test
    fun theMaskingIsStable() {
        ScrubCorpus.pairs.forEach { (input, _) ->
            listOf(0, 1, 50, 300, 1000, -1).forEach { maxChars ->
                val once = PhScrub.message(input, maxChars).orEmpty()
                assertEquals("input '$input', $maxChars characters", once, PhScrub.message(once, maxChars))
                assertTrue("'$once' is longer than $maxChars", once.length <= maxChars.coerceAtLeast(0))
            }
        }
    }

    @Test
    fun randomMessagesNeverLeak() {
        val random = Random(20261226)

        fun text(
            characters: String,
            length: IntRange,
        ) = String(CharArray(length.random(random)) { characters.random(random) })

        fun word(length: IntRange = 5..10) = text(LETTERS, length)

        repeat(500) {
            // The digit makes each value one that no other part of the message can hold by chance.
            val email = "${word()}7@${word()}.org"
            val token = List(7) { text(LETTERS + DIGITS, 4..5) }.joinToString("-")
            val jwt = "eyJ${word()}.${word()}.${word()}"
            val password = "${word()}8"
            val search = "${word()}9"
            val json = "${word()}6"
            val sensitive =
                listOf(
                    email,
                    token,
                    jwt,
                    "https://${word()}:$password@example.org/${word()}?q=$search",
                    """{"name":"$json"}""",
                )
            val words = List(random.nextInt(0, 10)) { word(1..12) }
            val message = (sensitive + words).shuffled(random).joinToString(" ")

            val masked = PhScrub.message(message, Int.MAX_VALUE).orEmpty()

            listOf(email, token, jwt, password, search, json).forEach {
                assertFalse("'$it' is left in '$masked', from '$message'", masked.contains(it))
            }
            assertEquals("from '$message'", masked, PhScrub.message(masked, Int.MAX_VALUE))
        }
    }

    @Test
    fun theUrlsAndThePaths() {
        listOf(
            Triple("https://vndb.org/v17", "https://vndb.org/<id>", "/<id>"),
            Triple("https://vndb.org", "https://vndb.org", "/"),
            Triple("https://vndb.org/", "https://vndb.org/", "/"),
            Triple("https://vndb.org/a/b2/c?x=1#f", "https://vndb.org/a/<id>/c?<query>", "/a/<id>/c"),
            Triple("https://vndb.org/a?", "https://vndb.org/a?", "/a"),
            Triple("https://vndb.org/a?<query", "https://vndb.org/a?<query", "/a"),
            Triple("http://u:p@host:8080/x", "http://host:8080/x", "/x"),
            Triple("https://h/abcdefghijklmnopqrst", "https://h/<redacted>", "/<redacted>"),
            Triple("/kana/vn", "/kana/vn", "/kana/vn"),
            Triple("", "", "/"),
        ).forEach { (input, url, path) ->
            assertEquals("maskUrl of '$input'", url, PhScrub.maskUrl(input))
            assertEquals("maskPath of '$input'", path, PhScrub.maskPath(input))
        }
    }

    @Test
    fun theListOfExceptions() {
        fun list() =
            listOf(
                mapOf("type" to "A", "value" to "mail bob@example.org"),
                mapOf("type" to "B", "value" to "password=hunter2"),
                mapOf("type" to "C"),
                mapOf("type" to "D", "value" to 5),
                "not a map",
            )
        val input = list()

        val masked = PhScrub.exceptionList(input, ScrubCorpus.MAX_CHARS)
        val redacted = PhScrub.redactedList(input)

        val rest = list().drop(2)
        assertEquals(
            listOf(mapOf("type" to "A", "value" to "mail <email>"), mapOf("type" to "B", "value" to "password=<redacted>")) + rest,
            masked,
        )
        assertEquals(
            listOf(mapOf("type" to "A", "value" to "<redacted>"), mapOf("type" to "B", "value" to "<redacted>")) + rest,
            redacted,
        )
        assertEquals("the input is not modified", list(), input)
        listOf(null, "a text").forEach {
            assertEquals(it, PhScrub.exceptionList(it, ScrubCorpus.MAX_CHARS))
            assertEquals(it, PhScrub.redactedList(it))
        }
    }

    private companion object {
        const val LETTERS = "abcdefghijklmnopqrstuvwxyz"
        const val DIGITS = "0123456789"
    }
}
