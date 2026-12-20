package org.vndba.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.url
import io.ktor.client.statement.HttpResponse
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteChannel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.CopyOnWriteArrayList
import javax.net.ssl.SSLException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Answers the request number `index` (from 0). */
private typealias Handler = suspend MockRequestHandleScope.(Int) -> HttpResponseData

@OptIn(ExperimentalCoroutinesApi::class)
class HttpCallerTest {
    private val defaultPolicy = RetryPolicy(3, listOf(2.seconds, 4.seconds, 8.seconds), 30.seconds)
    private val noRetry = RetryPolicy(0, emptyList(), 30.seconds)

    private class Harness(
        scope: TestScope,
        policy: RetryPolicy,
        capacity: Int,
        interval: Duration,
        maxErrorBodyChars: Int,
        handler: Handler,
    ) {
        private val origin = scope.currentTime

        /** The virtual time of every request that reached the engine, in milliseconds after the harness was built. */
        val times = CopyOnWriteArrayList<Long>()
        private val client =
            HttpClient(
                MockEngine {
                    val index = times.size
                    times += scope.currentTime - origin
                    handler(index)
                },
            ) {
                expectSuccess = false
                followRedirects = false
            }
        val caller = HttpCaller(client, TokenBucket(capacity, interval, scope.testScheduler.timeSource), policy, maxErrorBodyChars)

        suspend fun call(endpoint: String = "GET /thing"): HttpResponse = caller.execute(endpoint) { url("https://example.test/thing") }
    }

    private fun TestScope.harness(
        policy: RetryPolicy = defaultPolicy,
        capacity: Int = 10,
        interval: Duration = 1600.milliseconds,
        maxErrorBodyChars: Int = MAX_ERROR_BODY_CHARS,
        handler: Handler,
    ) = Harness(this, policy, capacity, interval, maxErrorBodyChars, handler)

    private suspend fun Harness.failure(endpoint: String = "GET /thing"): Throwable =
        try {
            call(endpoint)
            fail("a failure was expected")
            error("unreachable")
        } catch (failure: NetworkException) {
            failure
        } catch (failure: CancellationException) {
            failure
        }

    private fun MockRequestHandleScope.status(
        code: Int,
        body: String = "",
        vararg headers: Pair<String, String>,
    ) = respond(
        content = body,
        status = HttpStatusCode(code, "status $code"),
        headers = Headers.build { headers.forEach { (name, value) -> append(name, value) } },
    )

    /** The coroutines library may copy an exception to recover its stack trace: compare its type and message. */
    private fun assertSameCause(
        expected: Throwable,
        actual: Throwable?,
    ) {
        assertNotNull(actual)
        assertEquals(expected::class, actual!!::class)
        assertEquals(expected.message, actual.message)
    }

    @Test
    fun returnsTheResponseFor2xx() =
        runTest {
            listOf(200, 204, 299).forEach { code ->
                val harness = harness { status(code) }
                assertEquals(code, harness.call().status.value)
            }
        }

    @Test
    fun mapsEachStatusToItsError() =
        runTest {
            val expectations: Map<Int, (NetworkException) -> Unit> =
                mapOf(
                    401 to { e -> assertTrue(e is NetworkException.Unauthorized) },
                    429 to { e -> assertTrue(e is NetworkException.RateLimited) },
                    500 to { e -> assertEquals(500, (e as NetworkException.Server).status) },
                    503 to { e -> assertEquals(503, (e as NetworkException.Server).status) },
                    599 to { e -> assertEquals(599, (e as NetworkException.Server).status) },
                    400 to { e -> assertEquals(400, (e as NetworkException.Unknown).status) },
                    403 to { e -> assertEquals(403, (e as NetworkException.Unknown).status) },
                    404 to { e -> assertEquals(404, (e as NetworkException.Unknown).status) },
                    301 to { e -> assertEquals(301, (e as NetworkException.Unknown).status) },
                    100 to { e -> assertEquals(100, (e as NetworkException.Unknown).status) },
                    600 to { e -> assertEquals(600, (e as NetworkException.Unknown).status) },
                    99 to { e -> assertEquals(99, (e as NetworkException.Unknown).status) },
                )
            expectations.forEach { (code, verify) ->
                val harness = harness(policy = noRetry) { status(code, "body of $code") }
                val failure = harness.failure() as NetworkException
                verify(failure)
                if (failure is NetworkException.Unknown) assertEquals("body of $code", failure.body)
                assertEquals("status $code", 1, harness.times.size)
            }
        }

    @Test
    fun mapsIoExceptionsToOffline() =
        runTest {
            listOf(
                SocketTimeoutException("timeout"),
                UnknownHostException("host"),
                SSLException("tls"),
                ConnectException("refused"),
            ).forEach { cause ->
                val harness = harness { throw cause }
                val failure = harness.failure() as NetworkException.Offline
                assertSameCause(cause, failure.cause)
                assertEquals(1, harness.times.size)
            }
        }

    @Test
    fun mapsOtherExceptionsToUnknownWithNoStatus() =
        runTest {
            val cause = IllegalStateException("broken")
            val failure = harness { throw cause }.failure() as NetworkException.Unknown
            assertNull(failure.status)
            assertNull(failure.body)
            assertSameCause(cause, failure.cause)
        }

    @Test
    fun everyFailureIsOneOfTheSixTypes() =
        runTest {
            val handlers: List<Handler> =
                listOf(
                    { throw IOException("io") },
                    { throw IllegalArgumentException("other") },
                    { status(401) },
                    { status(429) },
                    { status(500) },
                    { status(404, "nope") },
                    { status(302) },
                )
            handlers.forEach { handler ->
                val harness = harness(policy = noRetry, handler = handler)
                val failure = harness.failure()
                assertTrue(failure.toString(), failure is NetworkException)
            }
        }

    @Test
    fun cancellationIsNeverWrapped() =
        runTest {
            val failure = harness { throw CancellationException("stop") }.failure()
            assertTrue(failure.toString(), failure is CancellationException)
            assertTrue(failure.toString(), failure !is NetworkException)
        }

    @Test
    fun unknownBodyIsCutAt200Characters() =
        runTest {
            val cases =
                mapOf(
                    "x".repeat(200) to "x".repeat(200),
                    "x".repeat(201) to "x".repeat(200),
                    "" to "",
                    // A surrogate pair that straddles the cut is dropped whole: no lone surrogate is kept.
                    "x".repeat(199) + "😀" to "x".repeat(199),
                    "é".repeat(500) to "é".repeat(200),
                )
            cases.forEach { (body, expected) ->
                val failure = harness(policy = noRetry) { status(400, body) }.failure() as NetworkException.Unknown
                assertEquals(expected, failure.body)
                assertTrue(failure.body!!.length <= 200)
            }
        }

    @Test
    fun theBodyLimitIsAParameter() =
        runTest {
            val failure = harness(policy = noRetry, maxErrorBodyChars = 5) { status(400, "abcdefghij") }.failure()
            assertEquals("abcde", (failure as NetworkException.Unknown).body)
            val none = harness(policy = noRetry, maxErrorBodyChars = 0) { status(400, "abc") }.failure()
            assertEquals("", (none as NetworkException.Unknown).body)
        }

    @Test
    fun unknownBodyIsNullWhenTheTextCannotBeRead() =
        runTest {
            val failure =
                harness(policy = noRetry) {
                    // A `Content-Type` that does not parse: reading the text throws, and the status is reported alone.
                    status(400, "text", HttpHeaders.ContentType to "not a content type")
                }.failure() as NetworkException.Unknown
            assertEquals(400, failure.status)
            assertNull(failure.body)
        }

    @Test
    fun retriesA429WithTheBackoffWhenRetryAfterIsAbsent() =
        runTest {
            val harness = harness { status(429) }
            val failure = harness.failure() as NetworkException.RateLimited
            assertNull(failure.retryAfter)
            // 4 requests: at once, then after 2 s, 4 s and 8 s.
            assertEquals(listOf(0L, 2000L, 6000L, 14_000L), harness.times)
        }

    @Test
    fun aRetrySucceedsWhenTheServerRecovers() =
        runTest {
            val harness = harness { index -> if (index < 2) status(429) else status(200) }
            assertEquals(200, harness.call().status.value)
            assertEquals(listOf(0L, 2000L, 6000L), harness.times)
        }

    @Test
    fun retryAfterIsHonoured() =
        runTest {
            val harness = harness { index -> if (index == 0) status(429, "", HttpHeaders.RetryAfter to "5") else status(200) }
            harness.call()
            assertEquals(listOf(0L, 5000L), harness.times)
        }

    @Test
    fun retryAfterZeroRetriesAfterOneRefillInterval() =
        runTest {
            val harness = harness { index -> if (index == 0) status(429, "", HttpHeaders.RetryAfter to "0") else status(200) }
            harness.call()
            assertEquals(listOf(0L, 1600L), harness.times)
        }

    @Test
    fun retryAfterOf30SecondsIsWaited() =
        runTest {
            val harness = harness { index -> if (index == 0) status(429, "", HttpHeaders.RetryAfter to "30") else status(200) }
            harness.call()
            assertEquals(listOf(0L, 30_000L), harness.times)
        }

    @Test
    fun retryAfterOf31SecondsEndsTheCallAtOnce() =
        runTest {
            val harness = harness { status(429, "", HttpHeaders.RetryAfter to "31") }
            val failure = harness.failure() as NetworkException.RateLimited
            assertEquals(31.seconds, failure.retryAfter)
            assertEquals(listOf(0L), harness.times)
        }

    @Test
    fun retryAfterAsAnHttpDateIsTreatedAsAbsent() =
        runTest {
            val date = "Wed, 21 Oct 2026 07:28:00 GMT"
            val harness = harness { index -> if (index == 0) status(429, "", HttpHeaders.RetryAfter to date) else status(200) }
            harness.call()
            assertEquals(listOf(0L, 2000L), harness.times)
        }

    @Test
    fun retryAfterGarbageIsTreatedAsAbsent() =
        runTest {
            listOf("-1", "1.5", "", "abc", "1234567890").forEach { garbage ->
                val harness = harness { index -> if (index == 0) status(429, "", HttpHeaders.RetryAfter to garbage) else status(200) }
                harness.call()
                assertEquals("'$garbage'", listOf(0L, 2000L), harness.times)
            }
            // Nine digits are a number: above 30 s, so the call ends at once.
            val harness = harness { status(429, "", HttpHeaders.RetryAfter to "999999999") }
            val failure = harness.failure() as NetworkException.RateLimited
            assertEquals(999_999_999.seconds, failure.retryAfter)
            assertEquals(1, harness.times.size)
        }

    @Test
    fun every429DrainsTheBucket() =
        runTest {
            val harness = harness(policy = noRetry) { index -> if (index == 0) status(429) else status(200) }
            harness.failure()
            harness.call()
            // The first call ended with a 429: the second one waited one refill interval for its token.
            assertEquals(listOf(0L, 1600L), harness.times)
        }

    @Test
    fun everyRetryTakesAToken() =
        runTest {
            val harness =
                harness(interval = 10.seconds) { index -> if (index == 0) status(429, "", HttpHeaders.RetryAfter to "0") else status(200) }
            harness.call()
            assertEquals(listOf(0L, 10_000L), harness.times)
            val second = harness(capacity = 1, interval = 10.seconds) { status(200) }
            second.call()
            second.call()
            assertEquals(listOf(0L, 10_000L), second.times)
        }

    @Test
    fun a500IsNeverRetried() =
        runTest {
            val harness = harness { status(500) }
            val failure = harness.failure() as NetworkException.Server
            assertEquals(500, failure.status)
            assertEquals(1, harness.times.size)
        }

    @Test
    fun theEndpointOfEveryErrorIsMethodAndPath() =
        runTest {
            val endpoint = "POST /things"
            listOf<Handler>(
                { throw IOException("io") },
                { status(401) },
                { status(429) },
                { status(500) },
                { status(400, "x") },
            ).forEach { handler ->
                val failure = harness(policy = noRetry, handler = handler).failure(endpoint) as NetworkException
                assertEquals(endpoint, failure.endpoint)
                assertTrue(failure.message, endpoint in failure.message.orEmpty())
            }
        }

    @Test
    fun anIoExceptionWhileReadingAnErrorBodyIsOffline() =
        runTest {
            val harness =
                harness(policy = noRetry) {
                    val channel = ByteChannel()
                    channel.cancel(IOException("connection reset"))
                    respond(content = channel, status = HttpStatusCode.BadRequest)
                }
            assertNotNull(harness.failure() as NetworkException.Offline)
        }

    @Test
    fun noErrorTextHoldsARequestHeader() =
        runTest {
            val request: HttpRequestBuilder.() -> Unit = {
                url("https://example.test/thing")
                headers.append(HttpHeaders.Authorization, "Token SECRETTOKEN")
            }
            val harness = harness(policy = noRetry) { status(401) }
            val failure = runCatching { harness.caller.execute("GET /thing", request) }.exceptionOrNull() as NetworkException
            assertTrue(failure.toString(), "SECRETTOKEN" !in failure.toString() && "SECRETTOKEN" !in failure.message.orEmpty())
        }
}
