package org.vndba.core.logging.posthog

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.vndba.core.logging.flag

internal class PostHogFeatureFlagReaderTest {
    @get:Rule val postHog = PostHogTestRule()

    @Serializable
    private data class Sample(
        val id: Int,
        val name: String,
    )

    private class Flag(
        val key: String,
        val payload: String?,
        val enabled: Boolean = true,
    )

    /** The answer of `/flags/?v=2`: a payload is a text that holds JSON. */
    private fun answerOf(flags: List<Flag>): String =
        flags.joinToString(prefix = """{"flags":{""", postfix = "}}") { flag ->
            val payload = flag.payload?.let { ""","payload":${JsonPrimitive(it)}""" }.orEmpty()
            """"${flag.key}":{"key":"${flag.key}","enabled":${flag.enabled},"metadata":{"id":1,"version":1$payload}}"""
        }

    private inline fun <reified T : Any> assertRead(vararg expected: Pair<String, T?>) = expected.forEach { (key, value) -> assertEquals(key, value, postHog.flagReader.flag<T>(key)) }

    @Test
    fun theAnswerOfTheServer() =
        runBlocking {
            assertFalse("before any start", postHog.flagReader.reload())
            assertNull(postHog.flagReader.flag<Boolean>("on"))

            val flags =
                listOf(
                    Flag("five", "5"),
                    Flag("fiveDecimal", "5.0"),
                    Flag("fiveText", "\"5\""),
                    Flag("decimal", "99.9"),
                    Flag("tooLarge", "2147483648"),
                    Flag("letter", "\"a\""),
                    Flag("true", "true"),
                    Flag("numbers", "[1]"),
                    Flag("half", "0.5"),
                    Flag("halfText", "\"0.5\""),
                    Flag("text", "\"x\""),
                    Flag("texts", """["A","B"]"""),
                    Flag("empty", "[]"),
                    Flag("mixed", """["A",1]"""),
                    Flag("oneText", "\"A\""),
                    Flag("waits", "[2,4.5]"),
                    Flag("object", """{"id":1,"name":"n","other":2}"""),
                    Flag("incomplete", """{"id":1}"""),
                    Flag("on", null),
                    Flag("off", null, enabled = false),
                    Flag("offWithAValue", "7", enabled = false),
                )
            postHog.server.flags = { FakePostHogServer.answer(answerOf(flags)) }
            postHog.accept()
            assertTrue(postHog.flagReader.reload())

            assertRead<Int>("five" to 5, "fiveDecimal" to 5, "fiveText" to 5, "offWithAValue" to 7)
            assertRead<Int>("decimal" to null, "tooLarge" to null, "letter" to null, "true" to null, "numbers" to null)
            assertRead<Int>("on" to null)
            assertRead<Double>("half" to 0.5, "halfText" to 0.5, "five" to 5.0)
            assertRead<String>("text" to "x", "five" to null)
            assertRead<List<String>>("texts" to listOf("A", "B"), "empty" to emptyList(), "mixed" to null, "oneText" to null)
            assertRead<List<Double>>("waits" to listOf(2.0, 4.5))
            assertRead<Sample>("object" to Sample(1, "n"), "incomplete" to null)
            assertRead<Boolean>("true" to true, "on" to true, "off" to false, "absent" to null)

            postHog.server.flags = { FakePostHogServer.answer("{}", code = 500) }
            assertFalse("after an error of the server", postHog.flagReader.reload())
        }

    /** One request gives every flag. The second reload and the stop wait for what a read would have sent. */
    @Test
    fun readingAFlagSendsNoRequest() =
        runBlocking {
            postHog.server.flags = { FakePostHogServer.answer(answerOf(listOf(Flag("five", "5"), Flag("on", null)))) }
            postHog.accept()
            assertTrue(postHog.flagReader.reload())

            repeat(3) {
                assertRead<Int>("five" to 5, "absent" to null)
                assertRead<Boolean>("on" to true)
            }

            assertTrue(postHog.flagReader.reload())
            postHog.refuse()
            // PostHog asks for its own configuration when it starts.
            val paths =
                postHog.server.requests
                    .map { it.path }
                    .filter { it != CONFIG_PATH }
            assertEquals("one request per reload, none per read", listOf(FLAGS_PATH, FLAGS_PATH), paths)
        }
}
