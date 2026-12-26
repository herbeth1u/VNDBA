package org.vndba.core.logging.posthog

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test

internal class PostHogStartTest {
    @get:Rule val postHog = PostHogTestRule()

    @Test
    fun withoutConsentNothingHappens() =
        runBlocking {
            postHog.analytics.reload()
            postHog.analytics.capture(IllegalStateException("not sent"))
            postHog.analytics.reload()

            assertEquals(emptyList<String>(), postHog.server.requests.map { it.path })
            assertFalse(postHog.queue.exists())
        }

    @Test
    fun aConsentStartsPostHogOnce() =
        runBlocking {
            postHog.accept()
            postHog.accept()
            waitUntil("the configuration is asked") { postHog.server.count(CONFIG_PATH) > 0 }
            // One thread of PostHog sends the two kinds of requests in order: a second configuration would be there.
            postHog.flagReader.reload()

            assertEquals(1, postHog.server.count(CONFIG_PATH))
            assertEquals(
                "GET",
                postHog.server.requests
                    .first { it.path == CONFIG_PATH }
                    .method,
            )
        }

    @Test
    fun aDebugBuildInstallsNoHandler() =
        runBlocking {
            postHog.server.config = { FakePostHogServer.answer(AUTOCAPTURE_ON) }
            val before = Thread.UncaughtExceptionHandler { _, _ -> }
            Thread.setDefaultUncaughtExceptionHandler(before)

            postHog.startApplication(isDebug = true)
            postHog.accept()
            postHog.flagReader.reload()
            assertSame(before, Thread.getDefaultUncaughtExceptionHandler())
            postHog.refuse()

            postHog.startApplication(isDebug = false)
            postHog.accept()
            postHog.flagReader.reload()
            assertNotSame(before, Thread.getDefaultUncaughtExceptionHandler())
            postHog.refuse()
            assertSame(before, Thread.getDefaultUncaughtExceptionHandler())
        }
}
