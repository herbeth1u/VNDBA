package org.vndba.core.logging.posthog

import com.posthog.PostHog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal class PostHogStopTest {
    @get:Rule val postHog = PostHogTestRule()

    /** Makes the server hold the answer to the events until the latch is open. */
    private fun holdTheEvents(): CountDownLatch {
        val release = CountDownLatch(1)
        postHog.server.events = {
            release.await(30, TimeUnit.SECONDS)
            FakePostHogServer.answer("""{"results":{}}""")
        }
        return release
    }

    /**
     * Returns when the server has the request. One thread sends the events of the whole process, so a request that
     * leaves later would meet the next answer of the server, and hold this thread.
     */
    private suspend fun captureAndSend(throwable: Throwable) {
        val before = postHog.server.count(EVENTS_PATH)
        postHog.captureAndStore(throwable)
        PostHog.flush()
        waitUntil("the server has the event") { postHog.server.count(EVENTS_PATH) > before }
    }

    @Test
    fun theQueueIsSentBeforeTheStop() =
        runBlocking {
            postHog.accept()
            repeat(3) { postHog.captureAndStore(IllegalStateException("error $it")) }

            postHog.refuse()

            assertEquals(List(3) { "error $it" }, postHog.server.receivedEvents().flatMap { it.messages })
            assertFalse(postHog.queue.exists())
        }

    /**
     * PostHog ignores a flush while another one runs, and sends by itself every 30 s only. The limit of the stop is above
     * the one of `waitUntil`, so the stop ends in time only when it asks again.
     */
    @Test
    fun aStopAsksAgainWhenItsFlushWasIgnored() =
        runBlocking {
            postHog.startApplication(drainTimeout = 60.seconds)
            val release = holdTheEvents()
            postHog.accept()
            captureAndSend(IllegalStateException("first"))
            postHog.analytics.capture(IllegalStateException("second"))

            val stop = launch(Dispatchers.Default) { postHog.refuse() }
            // Lets the first flush of the stop be ignored. Too short, it would only make the test easier.
            delay(200.milliseconds)
            release.countDown()

            waitUntil("the stop ends") { stop.isCompleted }
            assertFalse(postHog.queue.exists())
        }

    @Test
    fun aServerThatFailsDoesNotKeepTheReports() =
        runBlocking {
            postHog.startApplication(drainTimeout = 200.milliseconds)

            postHog.server.events = { FakePostHogServer.answer("{}", code = 500) }
            postHog.accept()
            captureAndSend(IllegalStateException("refused by the server"))
            postHog.refuse()
            assertFalse("with an error of the server", postHog.queue.exists())

            val release = holdTheEvents()
            postHog.accept()
            captureAndSend(IllegalStateException("held by the server"))
            postHog.refuse()
            assertFalse("with an answer that does not come", postHog.queue.exists())
            release.countDown()

            postHog.accept()
            postHog.captureAndStore(IllegalStateException("without a server"))
            postHog.server.close()
            postHog.refuse()
            assertFalse("without a server", postHog.queue.exists())
        }

    @Test
    fun aNewConsentStartsAgain() =
        runBlocking {
            postHog.accept()
            waitUntil("the first configuration is asked") { postHog.server.count(CONFIG_PATH) == 1 }
            postHog.refuse()

            postHog.accept()
            waitUntil("the second configuration is asked") { postHog.server.count(CONFIG_PATH) == 2 }
            postHog.captureAndStore(IllegalStateException("after the second consent"))
            postHog.refuse()

            assertEquals(
                listOf("after the second consent"),
                postHog.server.receivedEvents().flatMap { it.messages },
            )
        }

    @Test
    fun aCancelledStopStillStops() =
        runBlocking {
            val release = holdTheEvents()
            postHog.accept()
            postHog.captureAndStore(IllegalStateException("waiting"))
            postHog.settings.consentGranted = false
            val stop = launch(Dispatchers.Default) { postHog.analytics.reload() }
            waitUntil("the stop sends the queue") { postHog.server.count(EVENTS_PATH) == 1 }

            stop.cancelAndJoin()
            assertFalse(postHog.queue.exists())

            release.countDown()
            postHog.accept()
            waitUntil("PostHog starts again") { postHog.server.count(CONFIG_PATH) == 2 }
        }

    @Test
    fun aRefusalAtTheStartDeletesTheQueue() =
        runBlocking {
            File(postHog.queue, "phc_test/left.event").apply { parentFile.mkdirs() }.writeText("{}")

            postHog.refuse()

            assertFalse(postHog.queue.exists())
            assertEquals(0, postHog.server.requests.size)
        }

    @Test
    fun randomChoicesEndOnTheLastOne() =
        runBlocking {
            val random = Random(20261226)
            repeat(50) { draw ->
                val choices = List(random.nextInt(2, 7)) { random.nextBoolean() }
                coroutineScope {
                    choices.forEach { granted ->
                        postHog.settings.consentGranted = granted
                        launch(Dispatchers.Default) { postHog.analytics.reload() }
                    }
                }

                val error = IllegalStateException("draw $draw")
                if (choices.last()) postHog.captureAndStore(error) else postHog.analytics.capture(error)
                // The stop sends what is waiting, so nothing is left to come after it.
                postHog.refuse()

                val received = postHog.server.receivedEvents().flatMap { it.messages }
                assertEquals("draw $draw of $choices", if (choices.last()) 1 else 0, received.count { it == "draw $draw" })
            }
        }
}
