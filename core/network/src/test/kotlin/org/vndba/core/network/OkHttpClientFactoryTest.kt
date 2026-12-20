package org.vndba.core.network

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.ConnectionSpec
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class OkHttpClientFactoryTest {
    private val servers = mutableListOf<MockWebServer>()
    private val cleartext = listOf(ConnectionSpec.CLEARTEXT)

    @After
    fun stopServers() = servers.forEach { it.close() }

    private fun server(vararg responses: MockResponse): MockWebServer =
        MockWebServer().apply {
            responses.forEach { enqueue(it) }
            start()
            servers += this
        }

    private fun ok(): MockResponse =
        MockResponse
            .Builder()
            .code(200)
            .body("ok")
            .build()

    private fun OkHttpClient.get(
        server: MockWebServer,
        userAgent: String? = null,
    ): Int {
        val request =
            Request
                .Builder()
                .url(server.url("/"))
                .apply { if (userAgent != null) header("User-Agent", userAgent) }
                .build()
        return newCall(request).execute().use { it.code }
    }

    private fun assertRejected(block: () -> Unit) {
        try {
            block()
            fail("IllegalArgumentException expected")
        } catch (expected: IllegalArgumentException) {
            assertFalse(expected.message.isNullOrBlank())
        }
    }

    @Test
    fun refusesCleartextByDefault() {
        val server = server(ok())
        try {
            createOkHttpClient().get(server)
            fail("a cleartext request must be refused")
        } catch (expected: IOException) {
            assertEquals("no byte was sent", 0, server.requestCount)
        }
    }

    @Test
    fun sendsTheUserAgentOnEveryRequest() {
        val server = server(ok(), ok())
        val client = createOkHttpClient(userAgent = "TestAgent/1.0", connectionSpecs = cleartext)
        client.get(server)
        client.get(server)
        repeat(2) { assertEquals("TestAgent/1.0", server.takeRequest().headers["User-Agent"]) }
    }

    @Test
    fun replacesAnExistingUserAgent() {
        val server = server(ok())
        createOkHttpClient(userAgent = "TestAgent/1.0", connectionSpecs = cleartext).get(server, userAgent = "ktor-client")
        assertEquals(listOf("TestAgent/1.0"), server.takeRequest().headers.values("User-Agent"))
    }

    @Test
    fun sendsNoUserAgentWhenNullIsGiven() {
        val server = server(ok())
        createOkHttpClient(connectionSpecs = cleartext).get(server, userAgent = "given-by-the-caller")
        assertEquals("given-by-the-caller", server.takeRequest().headers["User-Agent"])
        val other = server(ok())
        createOkHttpClient(connectionSpecs = cleartext).get(other)
        // OkHttp adds its own default value: the factory itself set nothing.
        assertTrue(
            other
                .takeRequest()
                .headers["User-Agent"]
                .orEmpty()
                .startsWith("okhttp"),
        )
    }

    @Test
    fun doesNotFollowARedirect() {
        listOf(302, 301).forEach { code ->
            val server =
                server(
                    MockResponse
                        .Builder()
                        .code(code)
                        .addHeader("Location", "/elsewhere")
                        .build(),
                    ok(),
                )
            assertEquals(code, createOkHttpClient(connectionSpecs = cleartext).get(server))
            assertEquals("no second request for $code", 1, server.requestCount)
        }
    }

    @Test
    fun appliesTheDefaultTimeouts() {
        val client = createOkHttpClient()
        assertEquals(10_000, client.connectTimeoutMillis)
        assertEquals(10_000, client.readTimeoutMillis)
        assertEquals(10_000, client.writeTimeoutMillis)
        assertEquals(15_000, client.callTimeoutMillis)
        assertEquals(0, createOkHttpClient(callTimeout = Duration.ZERO).callTimeoutMillis)
    }

    @Test
    fun rejectsNonPositiveTimeouts() {
        assertRejected { createOkHttpClient(connectTimeout = Duration.ZERO) }
        assertRejected { createOkHttpClient(readTimeout = Duration.ZERO) }
        assertRejected { createOkHttpClient(writeTimeout = (-1).seconds) }
        assertRejected { createOkHttpClient(callTimeout = (-1).seconds) }
    }

    @Test
    fun runsTheUserAgentInterceptorFirstThenTheGivenOnesInOrder() {
        val seen = mutableListOf<String>()

        fun recorder(name: String) =
            Interceptor { chain ->
                seen += "$name:${chain.request().header("User-Agent")}"
                chain.proceed(chain.request())
            }
        val server = server(ok())
        createOkHttpClient(
            userAgent = "TestAgent/1.0",
            connectionSpecs = cleartext,
            interceptors = listOf(recorder("a"), recorder("b")),
        ).get(server)
        assertEquals(listOf("a:TestAgent/1.0", "b:TestAgent/1.0"), seen)
    }

    @Test
    fun addsNoAuthorizationHeader() {
        val server = server(ok())
        createOkHttpClient(userAgent = "TestAgent/1.0", connectionSpecs = cleartext).get(server)
        assertNull(server.takeRequest().headers["Authorization"])
    }

    @Test
    fun hasNoLoggingInterceptor() {
        val bare = createOkHttpClient()
        assertTrue(bare.interceptors.isEmpty())
        assertTrue(bare.networkInterceptors.isEmpty())
        val withAgent = createOkHttpClient(userAgent = "TestAgent/1.0")
        assertEquals(1, withAgent.interceptors.size)
        assertTrue(withAgent.networkInterceptors.isEmpty())
        assertNotNull(withAgent.interceptors.single())
        assertFalse(withAgent.interceptors.any { it.javaClass.name.contains("Logging") })
    }

    @Test
    fun followsNoRedirectAndKeepsTheModernTlsSpecByDefault() {
        val client = createOkHttpClient()
        assertFalse(client.followRedirects)
        assertFalse(client.followSslRedirects)
        assertEquals(listOf(ConnectionSpec.MODERN_TLS), client.connectionSpecs)
    }
}
