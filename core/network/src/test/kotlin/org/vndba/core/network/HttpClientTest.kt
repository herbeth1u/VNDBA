package org.vndba.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.compression.ContentEncoding
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.pluginOrNull
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.ConnectionSpec
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

/** The plugins that `createHttpClient` installs, and the timeouts and logging they carry (`API-CLI-3`, `API-CLI-12`). */
class HttpClientTest {
    private val servers = mutableListOf<MockWebServer>()

    @After
    fun stopServers() = servers.forEach { it.close() }

    private fun server(response: MockResponse): MockWebServer =
        MockWebServer().apply {
            enqueue(response)
            start()
            servers += this
        }

    private fun okHttp(readTimeout: Duration = 10.seconds) =
        createOkHttpClient(
            readTimeout = readTimeout,
            callTimeout = Duration.ZERO,
            connectionSpecs = listOf(ConnectionSpec.CLEARTEXT),
        )

    private fun url(server: MockWebServer) = server.url("/").toString()

    /** Reads a body that the server stalls for one second. */
    private fun stalledBody(): MockResponse =
        MockResponse
            .Builder()
            .code(200)
            .body("0123456789")
            .bodyDelay(1, TimeUnit.SECONDS)
            .build()

    /** Two seconds of body: 200 bytes, 10 bytes every 100 ms. */
    private fun throttledBody(bytes: Int = 200): MockResponse =
        MockResponse
            .Builder()
            .code(200)
            .body("x".repeat(bytes))
            .throttleBody(10, 100, TimeUnit.MILLISECONDS)
            .build()

    private fun HttpClient.assertEndsWithAnIoExceptionWithin(
        limit: Duration,
        url: String,
    ) = runBlocking {
        val elapsed =
            measureTime {
                try {
                    get(url).bodyAsText()
                    fail("an IOException was expected")
                } catch (expected: IOException) {
                    assertNotNull(expected)
                }
            }
        assertTrue("took $elapsed, limit $limit", elapsed < limit)
    }

    @Test
    fun installsOnlyTheRequestedPlugins() {
        val sink = HttpLogSink { }
        val bare = createHttpClient(okHttp())
        assertNotNull(bare.pluginOrNull(ContentNegotiation))
        assertNull(bare.pluginOrNull(HttpTimeout))
        assertNull(bare.pluginOrNull(ContentEncoding))
        assertNull(bare.pluginOrNull(Logging))

        val full =
            createHttpClient(
                okHttp(),
                timeouts = HttpTimeouts(10.seconds, 10.seconds, 15.seconds),
                encodings = setOf(HttpContentEncoding.Gzip),
                logging = HttpLogging(HttpLogLevel.Headers, setOf("Authorization"), sink),
            )
        assertNotNull(full.pluginOrNull(ContentNegotiation))
        assertNotNull(full.pluginOrNull(HttpTimeout))
        assertNotNull(full.pluginOrNull(ContentEncoding))
        assertNotNull(full.pluginOrNull(Logging))
    }

    @Test
    fun socketTimeoutEndsAStalledBody() {
        val client = createHttpClient(okHttp(), timeouts = HttpTimeouts(10.seconds, 300.milliseconds, Duration.ZERO))
        // The first request warms the JVM up, so that the limit below measures the timeout and not a class load.
        val warmUp =
            server(
                MockResponse
                    .Builder()
                    .code(200)
                    .body("ok")
                    .build(),
            )
        runBlocking { client.get(url(warmUp)).bodyAsText() }
        client.assertEndsWithAnIoExceptionWithin(900.milliseconds, url(server(stalledBody())))
    }

    @Test
    fun requestTimeoutEndsAThrottledBody() {
        val client = createHttpClient(okHttp(), timeouts = HttpTimeouts(10.seconds, 10.seconds, 500.milliseconds))
        val warmUp =
            server(
                MockResponse
                    .Builder()
                    .code(200)
                    .body("ok")
                    .build(),
            )
        runBlocking { client.get(url(warmUp)).bodyAsText() }
        client.assertEndsWithAnIoExceptionWithin(1500.milliseconds, url(server(throttledBody())))
    }

    @Test
    fun pluginTimeoutsWinOverTheFactoryValues() {
        val client =
            createHttpClient(
                okHttp(readTimeout = 60.seconds),
                timeouts = HttpTimeouts(10.seconds, 300.milliseconds, Duration.ZERO),
            )
        val warmUp =
            server(
                MockResponse
                    .Builder()
                    .code(200)
                    .body("ok")
                    .build(),
            )
        runBlocking { client.get(url(warmUp)).bodyAsText() }
        client.assertEndsWithAnIoExceptionWithin(900.milliseconds, url(server(stalledBody())))
    }

    @Test
    fun aRequestTimeoutOfZeroMeansNone() {
        val client = createHttpClient(okHttp(), timeouts = HttpTimeouts(10.seconds, 10.seconds, Duration.ZERO))
        val body = runBlocking { client.get(url(server(throttledBody(bytes = 150)))).bodyAsText() }
        assertEquals(150, body.length)
    }

    @Test
    fun timeoutsRejectInvalidValues() {
        listOf(
            { HttpTimeouts(Duration.ZERO, 1.seconds, 1.seconds) },
            { HttpTimeouts(1.seconds, Duration.ZERO, 1.seconds) },
            { HttpTimeouts(1.seconds, 1.seconds, (-1).seconds) },
            { HttpTimeouts((-1).seconds, 1.seconds, 1.seconds) },
        ).forEach { build ->
            try {
                val timeouts = build()
                fail("IllegalArgumentException expected, got $timeouts")
            } catch (expected: IllegalArgumentException) {
                assertFalse(expected.message.isNullOrBlank())
            }
        }
        HttpTimeouts(1.seconds, 1.seconds, Duration.ZERO)
    }

    private fun loggedClient(level: HttpLogLevel = HttpLogLevel.Headers): Pair<HttpClient, CopyOnWriteArrayList<String>> {
        val lines = CopyOnWriteArrayList<String>()
        val logging = HttpLogging(level, setOf("authorization"), HttpLogSink { lines += it })
        return createHttpClient(okHttp(), logging = logging) to lines
    }

    @Test
    fun loggingSanitizesTheHeaders() {
        HttpLogLevel.entries.forEach { level ->
            val (client, lines) = loggedClient(level)
            val server =
                server(
                    MockResponse
                        .Builder()
                        .code(200)
                        .body("ok")
                        .build(),
                )
            runBlocking { client.get(url(server)) { header(HttpHeaders.Authorization, "Token SECRETTOKEN") } }
            val logged = lines.joinToString("\n")
            assertFalse("$level: $logged", "SECRETTOKEN" in logged)
            if (level == HttpLogLevel.Headers) assertTrue(logged, "Authorization: ***" in logged)
        }
    }

    @Test
    fun loggingNeverHoldsABody() {
        HttpLogLevel.entries.forEach { level ->
            val (client, lines) = loggedClient(level)
            val server =
                server(
                    MockResponse
                        .Builder()
                        .code(200)
                        .body("SECRETBODY")
                        .build(),
                )
            runBlocking { client.post(url(server)) { setBody("SECRETBODY") }.bodyAsText() }
            assertFalse("$level: ${lines.joinToString("\n")}", lines.any { "SECRETBODY" in it })
            assertTrue("something was logged at $level", lines.isNotEmpty())
        }
    }

    @Test
    fun logLevelHasNoBodyValue() {
        assertEquals(listOf(HttpLogLevel.Info, HttpLogLevel.Headers), HttpLogLevel.entries)
    }

    @Test
    fun noLoggingWhenNoneIsGiven() {
        val client = createHttpClient(okHttp())
        assertNull(client.pluginOrNull(Logging))
        val server =
            server(
                MockResponse
                    .Builder()
                    .code(200)
                    .body("ok")
                    .build(),
            )
        assertEquals("ok", runBlocking { client.get(url(server)).bodyAsText() })
    }
}
