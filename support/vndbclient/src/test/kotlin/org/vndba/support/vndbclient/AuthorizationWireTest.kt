package org.vndba.support.vndbclient

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.ConnectionSpec
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkException
import org.vndba.core.network.createOkHttpClient
import org.vndba.core.testing.RecordingErrorReporter
import java.util.concurrent.TimeUnit
import kotlin.time.Duration

/** The `Authorization` header on the real OkHttp stack: it goes to the configured host and nowhere else (`SEC-2`). */
class AuthorizationWireTest {
    private val servers = mutableListOf<MockWebServer>()
    private val token = "SECRETTOKEN123"

    @After
    fun stopServers() = servers.forEach { it.close() }

    private fun server(vararg responses: MockResponse): MockWebServer =
        MockWebServer().apply {
            responses.forEach { enqueue(it) }
            start()
            servers += this
        }

    private fun emptyPage(): MockResponse =
        MockResponse
            .Builder()
            .code(200)
            .addHeader("Content-Type", "application/json")
            .body(EMPTY_PAGE)
            .build()

    private fun apiOn(
        server: MockWebServer,
        reporter: RecordingErrorReporter = RecordingErrorReporter(),
    ): VndbApi =
        createVndbApi(
            okHttpClient = createOkHttpClient(callTimeout = Duration.ZERO, connectionSpecs = listOf(ConnectionSpec.CLEARTEXT)),
            errorReporter = reporter,
            config = VndbConfig(server.url("/kana").toString().trimEnd('/')),
        )

    private fun MockWebServer.nextRequest() = takeRequest(2, TimeUnit.SECONDS)

    @Test
    fun tokenGoesOnlyToTheConfiguredHost() {
        val other = server(emptyPage())
        val configured =
            server(
                MockResponse
                    .Builder()
                    .code(302)
                    .addHeader("Location", other.url("/stolen").toString())
                    .build(),
            )
        val reporter = RecordingErrorReporter()
        val failure =
            runBlocking {
                runCatching { apiOn(configured, reporter).query<JsonObject>(vnQuery(SAMPLE_FIELDS), VndbAuth.Token(token)) }
            }.exceptionOrNull()
        assertTrue("Unknown expected, got $failure", failure is NetworkException.Unknown)
        assertEquals(302, (failure as NetworkException.Unknown).status)
        assertEquals(1, configured.requestCount)
        assertEquals(0, other.requestCount)
    }

    @Test
    fun noHeaderWithoutAToken() {
        val server = server(emptyPage(), emptyPage())
        val api = apiOn(server)
        runBlocking {
            api.query<JsonObject>(vnQuery(SAMPLE_FIELDS))
            api.query<JsonObject>(vnQuery(SAMPLE_FIELDS), VndbAuth.Anonymous)
        }
        repeat(2) { assertNull(server.nextRequest()!!.headers["Authorization"]) }
    }

    @Test
    fun theHeaderIsTokenSpaceValue() {
        val server = server(emptyPage())
        runBlocking { apiOn(server).query<JsonObject>(vnQuery(SAMPLE_FIELDS), VndbAuth.Token(token)) }
        val request = server.nextRequest()!!
        assertEquals("Token $token", request.headers["Authorization"])
        assertEquals("/kana/vn", request.url.encodedPath)
        assertEquals(listOf("Token $token"), request.headers.values("Authorization"))
    }

    @Test
    fun anotherPortIsAnotherHostForTheCaller() {
        // The base URL decides where the header goes, not a redirect and not another server that happens to run.
        val first = server(emptyPage())
        val second = server(emptyPage())
        runBlocking { apiOn(first).query<JsonObject>(vnQuery(SAMPLE_FIELDS), VndbAuth.Token(token)) }
        assertEquals(1, first.requestCount)
        assertEquals(0, second.requestCount)
        runBlocking { apiOn(second).query<JsonObject>(vnQuery(SAMPLE_FIELDS), VndbAuth.Token("other-token")) }
        assertEquals(1, first.requestCount)
        assertEquals("Token other-token", second.nextRequest()!!.headers["Authorization"])
    }
}
