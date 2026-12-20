package org.vndba.core.network

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.ConnectionSpec
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

/** `L2-I3`: exactly one layer negotiates and decodes gzip (`API-CLI-6`). */
class GzipOnTheWireTest {
    private val json = """{"results":[{"id":"v1"}],"more":false}"""
    private val servers = mutableListOf<MockWebServer>()
    private val okHttp = createOkHttpClient(connectionSpecs = listOf(ConnectionSpec.CLEARTEXT))

    @After
    fun stopServers() = servers.forEach { it.close() }

    private fun gzip(text: String): Buffer {
        val bytes = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(text.toByteArray()) } }
        return Buffer().write(bytes.toByteArray())
    }

    private fun server(response: MockResponse): MockWebServer =
        MockWebServer().apply {
            enqueue(response)
            start()
            servers += this
        }

    private fun gzipResponse(code: Int = 200): MockResponse =
        MockResponse
            .Builder()
            .code(code)
            .addHeader("Content-Encoding", "gzip")
            .body(gzip(json))
            .build()

    @Test
    fun ktorAsksForGzipAndDecodesTheBody() =
        runBlocking {
            val server = server(gzipResponse())
            val client = createHttpClient(okHttp, encodings = setOf(HttpContentEncoding.Gzip))
            val body = client.get(server.url("/").toString()).bodyAsText()
            assertEquals(listOf("gzip"), server.takeRequest().headers.values("Accept-Encoding"))
            assertEquals(json, body)
        }

    @Test
    fun anErrorBodyInGzipIsDecoded() =
        runBlocking {
            val server = server(gzipResponse(code = 429))
            val client = createHttpClient(okHttp, encodings = setOf(HttpContentEncoding.Gzip))
            val response = client.get(server.url("/").toString())
            assertEquals(429, response.status.value)
            assertEquals(json, response.bodyAsText())
        }

    @Test
    fun aPlainBodyIsAlsoRead() =
        runBlocking {
            val server =
                server(
                    MockResponse
                        .Builder()
                        .code(200)
                        .body(json)
                        .build(),
                )
            val client = createHttpClient(okHttp, encodings = setOf(HttpContentEncoding.Gzip))
            assertEquals(json, client.get(server.url("/").toString()).bodyAsText())
        }

    @Test
    fun withoutTheEncodingTheOkHttpGzipStaysActive() =
        runBlocking {
            val server = server(gzipResponse())
            val client = createHttpClient(okHttp, encodings = emptySet())
            val body = client.get(server.url("/").toString()).bodyAsText()
            assertEquals(listOf("gzip"), server.takeRequest().headers.values("Accept-Encoding"))
            assertEquals(json, body)
        }
}
