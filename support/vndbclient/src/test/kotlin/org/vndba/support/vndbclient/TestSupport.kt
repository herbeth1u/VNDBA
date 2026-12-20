package org.vndba.support.vndbclient

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.network.HttpCaller
import org.vndba.core.network.NetworkJson
import org.vndba.core.network.RetryPolicy
import org.vndba.core.network.TokenBucket
import kotlin.time.TimeSource

/** Keeps what was reported (`ErrorReporter` fake: no mocking library). */
class RecordingErrorReporter : ErrorReporter {
    val captured = mutableListOf<Throwable>()

    override suspend fun capture(throwable: Throwable) {
        captured += throwable
    }
}

/** A `VndbApi` over a `MockEngine`, with the same `ContentNegotiation` as `createHttpClient`. */
class TestApi(
    val api: VndbApi,
    val engine: MockEngine,
    val reporter: RecordingErrorReporter,
) {
    val requests: List<HttpRequestData> get() = engine.requestHistory
}

fun testApi(
    settings: VndbClientSettings = VndbClientSettings(),
    timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
    reporter: RecordingErrorReporter = RecordingErrorReporter(),
    errorReporter: ErrorReporter = reporter,
    handler: MockRequestHandler,
): TestApi {
    val engine = MockEngine(handler)
    val client =
        HttpClient(engine) {
            expectSuccess = false
            followRedirects = false
            install(ContentNegotiation) { json(NetworkJson) }
        }
    val caller =
        HttpCaller(
            client = client,
            bucket = TokenBucket(settings.bucketCapacity, settings.bucketRefillInterval, timeSource),
            retryPolicy = RetryPolicy(settings.maxRetries, settings.backoff, settings.maxRetryAfter),
            maxErrorBodyChars = settings.maxErrorBodyChars,
        )
    return TestApi(VndbApi(caller, VndbConfig(), settings, errorReporter), engine, reporter)
}

fun MockRequestHandleScope.jsonResponse(
    body: String,
    status: HttpStatusCode = HttpStatusCode.OK,
): HttpResponseData = respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

fun HttpRequestData.bodyText(): String = (body as TextContent).text

fun HttpRequestData.bodyJson(): JsonElement = Json.parseToJsonElement(bodyText())

const val EMPTY_PAGE: String = """{"results":[],"more":false}"""

val SAMPLE_FIELDS: FieldSet = FieldSet("id,title")
