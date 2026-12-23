package org.vndba.core.testing

import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

fun MockRequestHandleScope.jsonResponse(
    body: String,
    status: HttpStatusCode = HttpStatusCode.OK,
): HttpResponseData = respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

fun HttpRequestData.bodyJson(): JsonElement = Json.parseToJsonElement((body as TextContent).text)

/** The text of a file of `src/test/resources/fixtures/` of the module that runs the test. */
fun fixture(name: String): String {
    val file = RecordingErrorReporter::class.java.classLoader.getResource("fixtures/$name")
    return requireNotNull(file) { "Missing fixture $name" }.readText()
}
