package org.vndba.support.vndbclient

import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.vndba.core.network.NetworkException
import org.vndba.core.network.createOkHttpClient
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.jsonResponse
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

@OptIn(ExperimentalCoroutinesApi::class)
class VndbClientSettingsTest {
    @Serializable
    private data class Item(
        val id: Int = 0,
    )

    private fun assertRejected(
        label: String,
        block: () -> Any,
    ) {
        try {
            val built = block()
            fail("$label must be rejected, got $built")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun defaultsAreTheDocumentedValues() {
        val settings = VndbClientSettings()
        assertEquals(10, settings.bucketCapacity)
        assertEquals(1_600.milliseconds, settings.bucketRefillInterval)
        assertEquals(3, settings.maxRetries)
        assertEquals(listOf(2.seconds, 4.seconds, 8.seconds), settings.backoff)
        assertEquals(30.seconds, settings.maxRetryAfter)
        assertEquals(500, settings.maxPages)
        assertEquals(100, settings.maxResultsPerPage)
        assertEquals(1000, settings.maxFilterPredicates)
        assertEquals(100, settings.maxIdsInOr)
        assertEquals(10.seconds, settings.connectTimeout)
        assertEquals(10.seconds, settings.socketTimeout)
        assertEquals(15.seconds, settings.callTimeout)
        assertEquals(200, settings.maxErrorBodyChars)
    }

    @Test
    fun everyMinimumIsEnforced() {
        assertRejected("capacity 0") { VndbClientSettings(bucketCapacity = 0) }
        assertRejected("refill 0") { VndbClientSettings(bucketRefillInterval = Duration.ZERO) }
        assertRejected("retries -1") { VndbClientSettings(maxRetries = -1) }
        assertRejected("backoff shorter than retries") { VndbClientSettings(maxRetries = 4) }
        assertRejected("backoff holding 0") { VndbClientSettings(backoff = listOf(2.seconds, Duration.ZERO, 8.seconds)) }
        assertRejected("retry-after -1") { VndbClientSettings(maxRetryAfter = (-1).seconds) }
        assertRejected("pages 0") { VndbClientSettings(maxPages = 0) }
        assertRejected("results 0") { VndbClientSettings(maxResultsPerPage = 0) }
        assertRejected("predicates 0") { VndbClientSettings(maxFilterPredicates = 0) }
        assertRejected("ids 0") { VndbClientSettings(maxIdsInOr = 0) }
        assertRejected("connect 0") { VndbClientSettings(connectTimeout = Duration.ZERO) }
        assertRejected("socket 0") { VndbClientSettings(socketTimeout = Duration.ZERO) }
        assertRejected("call -1") { VndbClientSettings(callTimeout = (-1).seconds) }
        assertRejected("error chars -1") { VndbClientSettings(maxErrorBodyChars = -1) }
    }

    @Test
    fun theMinimumsAreAccepted() {
        VndbClientSettings(
            bucketCapacity = 1,
            bucketRefillInterval = 1.milliseconds,
            maxRetries = 0,
            backoff = emptyList(),
            maxRetryAfter = Duration.ZERO,
            maxPages = 1,
            maxResultsPerPage = 1,
            maxFilterPredicates = 1,
            maxIdsInOr = 1,
            connectTimeout = 1.milliseconds,
            socketTimeout = 1.milliseconds,
            callTimeout = Duration.ZERO,
            maxErrorBodyChars = 0,
        )
    }

    @Test
    fun thereIsNoUpperBound() {
        VndbClientSettings(bucketCapacity = 1_000_000, maxPages = 1_000_000, maxResultsPerPage = 5_000)
    }

    @Test
    fun settingsReachTheBucketTheRetryPolicyAndTheCaller() =
        runTest {
            // Capacity 3: the 4th request waits one interval.
            val waits = testApi(VndbClientSettings(bucketCapacity = 3), testScheduler.timeSource) { jsonResponse(EMPTY_PAGE) }
            repeat(3) { waits.api.query<Item>(vnQuery(SAMPLE_FIELDS)) }
            assertEquals(0, currentTime)
            waits.api.query<Item>(vnQuery(SAMPLE_FIELDS))
            assertEquals(1_600, currentTime)

            // maxRetries 1: a call that always gets 429 ends after 2 requests.
            val retried =
                testApi(VndbClientSettings(maxRetries = 1), testScheduler.timeSource) {
                    respond("", HttpStatusCode.TooManyRequests)
                }
            try {
                retried.api.query<Item>(vnQuery(SAMPLE_FIELDS))
                fail("RateLimited expected")
            } catch (expected: NetworkException.RateLimited) {
                assertEquals(2, retried.requests.size)
            }

            // maxErrorBodyChars 5: the body of an unknown status is cut at 5.
            val cut =
                testApi(VndbClientSettings(maxErrorBodyChars = 5), testScheduler.timeSource) {
                    respond("0123456789", HttpStatusCode.BadRequest)
                }
            try {
                cut.api.query<Item>(vnQuery(SAMPLE_FIELDS))
                fail("Unknown expected")
            } catch (expected: NetworkException.Unknown) {
                assertEquals("01234", expected.body)
            }
        }

    @Test
    fun settingsReachTheTimeoutsOfTheKtorClient() {
        val server = MockWebServer()
        try {
            server.enqueue(
                MockResponse
                    .Builder()
                    .code(200)
                    .addHeader("Content-Type", "application/json")
                    .body("""{"results":[],"more":false}""")
                    .bodyDelay(1, TimeUnit.SECONDS)
                    .build(),
            )
            server.start()
            val api =
                createVndbApi(
                    okHttpClient = cleartextClient(),
                    errorReporter = RecordingErrorReporter(),
                    config = VndbConfig(server.url("/kana").toString().trimEnd('/')),
                    settingsProvider = { VndbClientSettings(socketTimeout = 300.milliseconds) },
                )
            val elapsed =
                measureTime {
                    val failure = runBlocking { runCatching { api.query<Item>(vnQuery(SAMPLE_FIELDS)) } }.exceptionOrNull()
                    assertTrue("Offline expected, got $failure", failure is NetworkException.Offline)
                }
            assertTrue("The stalled body must end within 1.5 s, took $elapsed", elapsed < 1500.milliseconds)
        } finally {
            server.close()
        }
    }

    private fun cleartextClient(): OkHttpClient = createOkHttpClient(callTimeout = Duration.ZERO, connectionSpecs = listOf(ConnectionSpec.CLEARTEXT))
}
