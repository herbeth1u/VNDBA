package org.vndba.core.logging.posthog

import com.posthog.PostHog
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

internal class PostHogCrashTest {
    @get:Rule val postHog = PostHogTestRule()

    @Test
    fun aCrashIsStoredThenSentAtTheNextStart() =
        runBlocking {
            // The number of stored events, at each call of the handler of before.
            val storedAtTheCrash = mutableListOf<Int>()
            Thread.setDefaultUncaughtExceptionHandler { _, _ -> storedAtTheCrash += postHog.storedEvents().size }
            postHog.server.config = { FakePostHogServer.answer(AUTOCAPTURE_ON) }
            postHog.accept()
            postHog.flagReader.reload()
            postHog.server.close()

            val installed = assertNotNullHandler()
            installed.uncaughtException(Thread.currentThread(), IllegalStateException("crash"))
            assertEquals(listOf(1), storedAtTheCrash)

            // The process dies: PostHog ends without the stop of the app, and the file stays.
            PostHog.close()
            assertEquals(1, postHog.storedEvents().size)

            postHog.startServer()
            postHog.startApplication()
            postHog.accept()
            waitUntil("the crash is sent") { postHog.server.receivedEvents().isNotEmpty() }
            postHog.refuse()

            val event = postHog.server.receivedEvents().single()
            assertEquals("\$exception", event.name)
            assertEquals(
                "fatal",
                event.properties
                    .getValue("\$exception_level")
                    .jsonPrimitive.content,
            )
            assertEquals(listOf("crash"), event.messages)
        }

    private fun assertNotNullHandler(): Thread.UncaughtExceptionHandler {
        val handler = Thread.getDefaultUncaughtExceptionHandler()
        assertNotNull(handler)
        return handler
    }
}
