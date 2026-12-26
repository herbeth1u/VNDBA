package org.vndba.support.vndbclient

import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteChannel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.scrub.PhScrub
import org.vndba.core.network.NetworkException
import org.vndba.core.testing.FakeAppInfo
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.bodyJson
import org.vndba.core.testing.jsonResponse
import org.vndba.support.vndbmodel.Page
import org.vndba.support.vndbmodel.VnId
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class VndbApiTest {
    @Serializable
    private data class Item(
        val id: Int,
        val name: String? = null,
    )

    @Serializable
    private data class WithVnId(
        val id: VnId,
    )

    private val query = vnQuery(SAMPLE_FIELDS)
    private val secret = "SECRETTOKEN123"

    private fun TestScope.api(
        settings: VndbClientSettings = VndbClientSettings(),
        reporter: RecordingErrorReporter = RecordingErrorReporter(),
        handler: io.ktor.client.engine.mock.MockRequestHandler,
    ) = testApi(settings, testScheduler.timeSource, reporter, handler = handler)

    private suspend fun failureOf(block: suspend () -> Any?): Throwable {
        try {
            val value = block()
            fail("a failure was expected, got $value")
        } catch (failure: NetworkException) {
            return failure
        }
        error("unreachable")
    }

    private fun page(
        number: Int,
        more: Boolean,
    ) = """{"results":[{"id":$number}],"more":$more}"""

    private fun pageNumberOf(request: io.ktor.client.request.HttpRequestData): Int =
        request
            .bodyJson()
            .jsonObject
            .getValue("page")
            .jsonPrimitive.int

    @Test
    fun queryPostsTheBodyToTheEndpointUnderTheBaseUrl() =
        runTest {
            val t = api { jsonResponse(EMPTY_PAGE) }
            val sent = vnQuery(SAMPLE_FIELDS, SearchFilter("clannad"), VnSort.SearchRank, results = 20, page = 2)
            t.api.query<Item>(sent)
            val request = t.requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("https://api.vndb.org/kana/vn", request.url.toString())
            assertEquals(sent.toJson(), request.bodyJson())
        }

    @Test
    fun queryDecodesThePage() =
        runTest {
            val t = api { jsonResponse("""{"results":[{"id":1,"name":"a"},{"id":2,"zzz":true}],"more":true,"count":2}""") }
            val result = t.api.query<Item>(query)
            assertEquals(listOf(Item(1, "a"), Item(2)), result.results)
            assertTrue(result.more)
            assertEquals(2, result.count)
        }

    @Test
    fun emptyResultsIsNotAnError() =
        runTest {
            val t = api { jsonResponse(EMPTY_PAGE) }
            val result = t.api.query<Item>(query)
            assertEquals(VndbPage<Item>(emptyList(), more = false), result)
            assertTrue(t.reporter.captured.isEmpty())
        }

    @Test
    fun getSendsTheParametersEncoded() =
        runTest {
            val t = api { jsonResponse("""{"id":1}""") }
            t.api.get<Item>("/ulist_labels", mapOf("fields" to "count", "x" to "a b&c=d"))
            val request = t.requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("https://api.vndb.org/kana/ulist_labels", request.url.toString().substringBefore('?'))
            assertEquals("count", request.url.parameters["fields"])
            assertEquals("a b&c=d", request.url.parameters["x"])
            assertFalse(request.url.encodedQuery.contains("&c=d"))
        }

    @Test
    fun authorizationIsSentOnlyForAToken() =
        runTest {
            val t = api { jsonResponse(EMPTY_PAGE) }
            t.api.query<Item>(query)
            t.api.query<Item>(query, VndbAuth.Token("abc"))
            t.api.query<Item>(query, VndbAuth.Anonymous)
            assertNull(t.requests[0].headers[HttpHeaders.Authorization])
            assertEquals("Token abc", t.requests[1].headers[HttpHeaders.Authorization])
            assertNull(t.requests[2].headers[HttpHeaders.Authorization])
        }

    @Test
    fun contentTypeIsApplicationJson() =
        runTest {
            val t = api { jsonResponse(EMPTY_PAGE) }
            t.api.query<Item>(query)
            assertEquals(
                ContentType.Application.Json,
                t.requests
                    .single()
                    .body.contentType,
            )
        }

    @Test
    fun noErrorTextContainsTheToken() =
        runTest {
            val auth = VndbAuth.Token(secret)
            val statuses = listOf(HttpStatusCode.BadRequest, HttpStatusCode.Unauthorized, HttpStatusCode.InternalServerError)
            statuses.forEach { status ->
                val t = api { respond("a body", status) }
                val failure = failureOf { t.api.query<Item>(query, auth) }
                val texts =
                    listOf(failure.toString(), failure.message.orEmpty(), (failure as NetworkException).endpoint) +
                        (failure as? NetworkException.Unknown)?.body.orEmpty() +
                        t.reporter.captured.flatMap { listOf(it.toString(), it.message.orEmpty()) }
                texts.forEach { assertFalse("'$it' holds the token", it.contains(secret)) }
            }
            val notJson = api { respond("a body", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "text/html")) }
            val malformed = failureOf { notJson.api.query<Item>(query, auth) } as NetworkException.Malformed
            assertFalse("'$malformed' holds the token", malformed.toString().contains(secret))
            val get = api { respond("", HttpStatusCode.Unauthorized) }
            val failure = failureOf { get.api.get<Item>("/authinfo", auth = auth) }
            assertFalse(failure.toString().contains(secret))
        }

    @Test
    fun pagesFollowMoreAndStopAtTheEnd() =
        runTest {
            val t = api { request -> jsonResponse(page(pageNumberOf(request), more = pageNumberOf(request) < 3)) }
            val pages = t.api.pages<Item>(query).toList()
            assertEquals(listOf(1, 2, 3), pages.map { it.results.single().id })
            assertEquals(listOf(1, 2, 3), t.requests.map(::pageNumberOf))

            val single = api { jsonResponse(page(1, more = false)) }
            single.api.pages<Item>(query).toList()
            assertEquals(1, single.requests.size)

            // An empty `results` with `more` true is followed: there is no inference from the size.
            val empty =
                api { request ->
                    jsonResponse("""{"results":[],"more":${pageNumberOf(request) < 2}}""")
                }
            assertEquals(
                2,
                empty.api
                    .pages<Item>(query)
                    .toList()
                    .size,
            )
        }

    @Test
    fun pagesStopWithMalformedAfterTheCap() =
        runTest {
            val t = api { request -> jsonResponse(page(pageNumberOf(request), more = true)) }
            val emitted = mutableListOf<VndbPage<Item>>()
            val failure =
                failureOf { t.api.pages<Item>(query).collect { emitted += it } }
            assertEquals(500, t.requests.size)
            assertEquals(500, emitted.size)
            assertEquals("PageLimitExceeded", (failure as NetworkException.Malformed).reason)
            assertEquals("POST /vn", failure.endpoint)
            assertEquals(listOf(failure), t.reporter.captured)
        }

    @Test
    fun pagesIsCold() =
        runTest {
            val t = api { jsonResponse(EMPTY_PAGE) }
            val flow = t.api.pages<Item>(query)
            assertTrue(t.requests.isEmpty())
            flow.toList()
            assertEquals(1, t.requests.size)
        }

    @Test
    fun pagesDoNotReportACollectorFailure() =
        runTest {
            val t = api { jsonResponse(page(1, more = true)) }
            try {
                t.api.pages<Item>(query).collect { throw IllegalStateException("collector failed") }
                fail("the collector failure must reach the caller")
            } catch (expected: IllegalStateException) {
                assertEquals("collector failed", expected.message)
            }
            assertTrue(t.reporter.captured.isEmpty())
            assertEquals(1, t.requests.size)
        }

    @Test
    fun aSecondCollectionStartsAgainAtTheFirstPage() =
        runTest {
            val t = api { request -> jsonResponse(page(pageNumberOf(request), more = pageNumberOf(request) < 2)) }
            val flow = t.api.pages<Item>(query)
            flow.toList()
            flow.toList()
            assertEquals(listOf(1, 2, 1, 2), t.requests.map(::pageNumberOf))
        }

    @Test
    fun pagesStopAfterTheFirstPageWhenTheCollectorStops() =
        runTest {
            val t = api { request -> jsonResponse(page(pageNumberOf(request), more = true)) }
            assertEquals(
                1,
                t.api
                    .pages<Item>(query)
                    .first()
                    .results
                    .single()
                    .id,
            )
            assertEquals(1, t.requests.size)
        }

    @Test
    fun decodeBuildsOneDtoFromOneElement() =
        runTest {
            val t = api { jsonResponse("""{"results":[{"id":5,"name":"x","extra":1}],"more":false}""") }
            val element =
                t.api
                    .query<JsonObject>(query)
                    .results
                    .single()
            assertEquals(Item(5, "x"), t.api.decode<Item>(element, VndbEndpoint.Vn))
        }

    @Test
    fun decodeReportsMalformed() =
        runTest {
            val t = api { jsonResponse(EMPTY_PAGE) }
            val element = Json.parseToJsonElement("""{"name":"x"}""")
            val failure = failureOf { t.api.decode<Item>(element, VndbEndpoint.Vn) } as NetworkException.Malformed
            assertEquals("MissingFieldException", failure.reason)
            assertEquals("POST /vn", failure.endpoint)
            assertEquals(listOf<Throwable>(failure), t.reporter.captured)
        }

    @Test
    fun malformedKeepsTheMessageOfTheDecoder() =
        runTest {
            val marker = "SECRETBODY"
            listOf("""{"results":[{"id":"$marker"}],"more":false}""", "not json $marker", """{"results":"$marker"}""").forEach { body ->
                val t = api { jsonResponse(body) }
                val failure = failureOf { t.api.query<Item>(query) } as NetworkException.Malformed
                assertNull(failure.cause)
                assertEquals("JsonDecodingException", failure.reason)
                assertTrue("'${failure.detail}' is not the message of the decoder", failure.detail.orEmpty().contains("JSON input:"))
                val masked = PhScrub.message(failure.message, 300).orEmpty()
                assertFalse("'$masked' holds a part of the body", masked.contains(marker))
            }
        }

    @Test
    fun malformedReasonIsTheCauseClassName() =
        runTest {
            suspend fun reasonOf(body: String): String {
                val t = api { jsonResponse(body) }
                return (failureOf { t.api.query<Item>(query) } as NetworkException.Malformed).reason
            }
            assertEquals("MissingFieldException", reasonOf("""{"results":[{"name":"x"}],"more":false}"""))
            assertEquals("JsonDecodingException", reasonOf(""))
            assertEquals("JsonDecodingException", reasonOf("null"))
            assertEquals("JsonDecodingException", reasonOf("""{"results":[{"id":"one"}]}"""))
            assertEquals("JsonDecodingException", reasonOf("<html>"))
        }

    @Test
    fun malformedWhenTheContentTypeIsNotJson() =
        runTest {
            val responses =
                listOf(
                    respondWith("<html></html>", "text/html"),
                    respondWith(EMPTY_PAGE, "text/plain"),
                    respondWith(EMPTY_PAGE, null),
                    respondWith("", null, HttpStatusCode.NoContent),
                )
            responses.forEach { (body, type, status) ->
                val t =
                    api {
                        val headers = if (type == null) headersOf() else headersOf(HttpHeaders.ContentType, type)
                        respond(body, status, headers)
                    }
                val failure = failureOf { t.api.query<Item>(query) } as NetworkException.Malformed
                assertEquals("$type $status", "NoTransformationFoundException", failure.reason)
            }
        }

    private data class Canned(
        val body: String,
        val type: String?,
        val status: HttpStatusCode,
    )

    private fun respondWith(
        body: String,
        type: String?,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = Canned(body, type, status)

    @Test
    fun cancellationIsNotWrapped() =
        runTest {
            val t = api { throw CancellationException("cancelled by the test") }
            try {
                t.api.query<Item>(query)
                fail("a CancellationException was expected")
            } catch (expected: CancellationException) {
                assertEquals("cancelled by the test", expected.message)
            }
            assertTrue(t.reporter.captured.isEmpty())
        }

    @Test
    fun cancellationIsNotReported() =
        runTest {
            val started = CompletableDeferred<Unit>()
            val t =
                api {
                    started.complete(Unit)
                    awaitCancellation()
                }
            val job = launch { t.api.query<Item>(query) }
            runCurrent()
            started.await()
            job.cancel()
            job.join()
            assertTrue(job.isCancelled)
            assertTrue(t.reporter.captured.isEmpty())
        }

    @Test
    fun onlyUnexpectedFailuresAreReported() =
        runTest {
            val offline = api { throw IOException("down") }
            val unauthorized = api { respond("", HttpStatusCode.Unauthorized) }
            val rateLimited = api { respond("", HttpStatusCode.TooManyRequests, headersOf(HttpHeaders.RetryAfter, "31")) }
            val server = api { respond("", HttpStatusCode.InternalServerError) }
            val malformed = api { jsonResponse("not json") }
            val unknown = api { respond("rejected", HttpStatusCode.BadRequest) }

            assertTrue(failureOf { offline.api.query<Item>(query) } is NetworkException.Offline)
            assertTrue(failureOf { unauthorized.api.query<Item>(query) } is NetworkException.Unauthorized)
            assertTrue(failureOf { rateLimited.api.query<Item>(query) } is NetworkException.RateLimited)
            assertTrue(failureOf { server.api.query<Item>(query) } is NetworkException.Server)
            assertTrue(failureOf { malformed.api.query<Item>(query) } is NetworkException.Malformed)
            assertTrue(failureOf { unknown.api.query<Item>(query) } is NetworkException.Unknown)

            listOf(offline, unauthorized, rateLimited, server).forEach { assertTrue(it.reporter.captured.isEmpty()) }
            assertEquals(1, malformed.reporter.captured.size)
            assertEquals(1, unknown.reporter.captured.size)
        }

    @Test
    fun aFailedCallIsReportedOnce() =
        runTest {
            val t =
                api { request ->
                    if (pageNumberOf(request) < 3) jsonResponse(page(pageNumberOf(request), more = true)) else respond("no", HttpStatusCode.BadRequest)
                }
            val failure = failureOf { t.api.pages<Item>(query).toList() }
            assertTrue(failure is NetworkException.Unknown)
            assertEquals(1, t.reporter.captured.size)
            assertEquals(3, t.requests.size)
        }

    @Test
    fun theReportedErrorIsTheRethrownInstance() =
        runTest {
            val t = api { respond("rejected", HttpStatusCode.BadRequest) }
            val failure = failureOf { t.api.query<Item>(query) }
            assertSame(failure, t.reporter.captured.single())
        }

    @Test
    fun aReporterThatIsCancelledRethrowsTheCancellation() =
        runTest {
            val cancelling =
                object : ErrorReporter {
                    override suspend fun capture(throwable: Throwable): Unit = throw CancellationException("cancelled while reporting")

                    override suspend fun reload() = Unit
                }
            val t = testApi(timeSource = testScheduler.timeSource, errorReporter = cancelling) { respond("rejected", HttpStatusCode.BadRequest) }
            try {
                t.api.query<Item>(query)
                fail("a CancellationException was expected")
            } catch (expected: CancellationException) {
                assertEquals("cancelled while reporting", expected.message)
            }
        }

    @Test
    fun anIoExceptionWhileReadingASuccessBodyIsOffline() =
        runTest {
            val t =
                api {
                    val channel = ByteChannel()
                    channel.cancel(IOException("connection reset"))
                    respond(channel, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                }
            assertTrue(failureOf { t.api.query<Item>(query) } is NetworkException.Offline)
            assertTrue(t.reporter.captured.isEmpty())
        }

    @Test
    fun resultsAboveTheSettingAreRejectedBeforeAnyRequest() =
        runTest {
            val t = api { jsonResponse(EMPTY_PAGE) }
            t.api.query<Item>(vnQuery(SAMPLE_FIELDS, results = 100))
            assertEquals(1, t.requests.size)
            assertRejected { t.api.query<Item>(vnQuery(SAMPLE_FIELDS, results = 101)) }
            assertRejected { t.api.pages<Item>(vnQuery(SAMPLE_FIELDS, results = 101)).toList() }
            assertEquals(1, t.requests.size)
            assertTrue(t.reporter.captured.isEmpty())

            val wide = api(VndbClientSettings(maxResultsPerPage = 200)) { jsonResponse(EMPTY_PAGE) }
            wide.api.query<Item>(vnQuery(SAMPLE_FIELDS, results = 150))
            assertEquals(1, wide.requests.size)
        }

    @Test
    fun predicatesAboveTheSettingAreRejected() =
        runTest {
            val t = api { jsonResponse(EMPTY_PAGE) }
            val ids = (1..1001).map { VnId(it) }
            t.api.query<Item>(vnQuery(SAMPLE_FIELDS, anyOfIds(ids.take(1000), maxIds = 1000)))
            assertEquals(1, t.requests.size)
            assertRejected { t.api.query<Item>(vnQuery(SAMPLE_FIELDS, anyOfIds(ids, maxIds = 1001))) }
            assertEquals(1, t.requests.size)
            assertTrue(t.reporter.captured.isEmpty())
        }

    /** The real module over an `OkHttpClient` that answers without a network. */
    @Test
    fun theClientConnectsAtTheFirstUse() =
        runTest {
            val answered = AtomicInteger()
            val reads = AtomicInteger()
            val offline =
                Interceptor { chain ->
                    answered.incrementAndGet()
                    Response
                        .Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "application/json")
                        .body(EMPTY_PAGE.toResponseBody("application/json".toMediaType()))
                        .build()
                }
            var answer = CompletableDeferred<VndbClientSettings>()
            val edges =
                module {
                    single<AppInfo> { FakeAppInfo() }
                    single<ErrorReporter> { RecordingErrorReporter() }
                    single(named(VNDB_OKHTTP_CLIENT)) { OkHttpClient.Builder().addInterceptor(offline).build() }
                    single<VndbClientSettingsProvider> {
                        VndbClientSettingsProvider {
                            reads.incrementAndGet()
                            answer.await()
                        }
                    }
                }
            val application = koinApplication { modules(vndbClientModule, edges) }
            try {
                val api = application.koin.get<VndbApi>()
                assertEquals("resolving reads nothing", 0, reads.get())

                answer.completeExceptionally(IllegalStateException("no settings"))
                val failure = runCatching { api.query<Item>(query) }.exceptionOrNull()
                assertEquals("no settings", failure?.message)
                assertEquals(0, answered.get())

                answer = CompletableDeferred()
                val calls = List(10) { launch { api.query<Item>(query) } }
                runCurrent()
                assertEquals("the ten calls wait for one read", 2, reads.get())
                answer.complete(VndbClientSettings(maxPages = 7))
                calls.joinAll()

                assertEquals(10, answered.get())
                assertEquals(7, api.settings().maxPages)
                assertEquals(2, reads.get())
            } finally {
                application.close()
            }
        }

    @Test
    fun pagesAreCheckedWhenTheyAreCollected() =
        runTest {
            val t = api { jsonResponse(EMPTY_PAGE) }

            val pages = t.api.pages<Item>(vnQuery(SAMPLE_FIELDS, results = 101))

            assertRejected { pages.toList() }
            assertTrue(t.requests.isEmpty())
        }

    private suspend fun assertRejected(block: suspend () -> Any?) {
        try {
            val value = block()
            fail("IllegalArgumentException expected, got $value")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun reifiedFunctionsDecodeTheTypeArgument() =
        runTest {
            val t =
                api { request ->
                    when {
                        request.method == HttpMethod.Get -> jsonResponse("""{"id":"v17"}""")
                        else -> jsonResponse("""{"results":[{"id":"v17"}],"more":false}""")
                    }
                }
            assertEquals(
                VnId(17),
                t.api
                    .query<WithVnId>(query)
                    .results
                    .single()
                    .id,
            )
            assertEquals(
                VnId(17),
                t.api
                    .pages<WithVnId>(query)
                    .toList()
                    .single()
                    .results
                    .single()
                    .id,
            )
            assertEquals(VnId(17), t.api.get<WithVnId>("/thing").id)
            val element = Json.parseToJsonElement("""{"id":"v17"}""")
            assertEquals(VnId(17), t.api.decode<WithVnId>(element, VndbEndpoint.Vn).id)
        }

    @Test
    fun aGetErrorNamesTheMethodAndThePath() =
        runTest {
            val t = api { respond("", HttpStatusCode.Unauthorized) }
            val failure = failureOf { t.api.get<Item>("/authinfo", auth = VndbAuth.Token("abc")) }
            assertEquals("GET /authinfo", (failure as NetworkException).endpoint)
        }

    @Test
    fun toPageKeepsOrderAndMore() {
        val page = VndbPage(results = listOf(1, 2, 3), more = true, count = 99).toPage { it * 2 }
        assertEquals(Page(listOf(2, 4, 6), hasMore = true), page)
        assertEquals(Page(emptyList<Int>(), hasMore = false), VndbPage<Int>().toPage { it })
    }

    @Test
    fun theBodyIsReadAsAJsonObjectToo() =
        runTest {
            val t = api { jsonResponse("""{"results":[{"id":5}],"more":false}""") }
            val element =
                t.api
                    .query<JsonObject>(query)
                    .results
                    .single()
            assertEquals(5, element.getValue("id").jsonPrimitive.int)
        }
}
