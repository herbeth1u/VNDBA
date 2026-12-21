package org.vndba.data.vnlist

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import org.junit.Assume.assumeTrue
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.network.HttpCaller
import org.vndba.core.network.NetworkJson
import org.vndba.core.network.RetryPolicy
import org.vndba.core.network.TokenBucket
import org.vndba.core.network.createOkHttpClient
import org.vndba.data.vnlist.remote.VnListRemoteDataSource
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.VndbClientSettings
import org.vndba.support.vndbclient.VndbConfig
import org.vndba.support.vndbclient.createVndbApi
import kotlin.coroutines.CoroutineContext

/** The token of the tests. It is made up: no real token is ever written in the repository (`SEC-2`). */
const val TEST_TOKEN: String = "test-token-value"

/** Keeps what was reported (`ErrorReporter` fake: no mocking library). */
class RecordingErrorReporter : ErrorReporter {
    val captured = mutableListOf<Throwable>()

    override suspend fun capture(throwable: Throwable) {
        captured += throwable
    }
}

/** Both dispatchers are the one of the test. */
class TestAppDispatchers(
    dispatcher: CoroutineDispatcher,
) : AppDispatchers {
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}

/** Counts how many times a block was dispatched on it, and runs the block at once. */
class CountingDispatcher : CoroutineDispatcher() {
    var count = 0
        private set

    override fun dispatch(
        context: CoroutineContext,
        block: Runnable,
    ) {
        count++
        block.run()
    }
}

/** The small database of the module, in memory, with the bundled driver (ARCH-DATA-5). The caller closes it. */
fun inMemoryListDatabase(): ListTestDatabase =
    Room
        .inMemoryDatabaseBuilder<ListTestDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()

/** A `VnListRemoteDataSource` whose engine fails on any request: the local tests send none. */
internal fun silentRemote(): VnListRemoteDataSource = VnListRemoteDataSource(testApi { error("A local test must not send a request") }.api)

/** A `VndbApi` over a `MockEngine`, with the same `ContentNegotiation` as `createHttpClient`. */
class TestApi(
    val api: VndbApi,
    val engine: MockEngine,
    val reporter: RecordingErrorReporter,
) {
    val requests: List<HttpRequestData> get() = engine.requestHistory
}

fun testApi(handler: MockRequestHandler): TestApi {
    val settings = VndbClientSettings()
    val reporter = RecordingErrorReporter()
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
            bucket = TokenBucket(settings.bucketCapacity, settings.bucketRefillInterval),
            retryPolicy = RetryPolicy(settings.maxRetries, settings.backoff, settings.maxRetryAfter),
            maxErrorBodyChars = settings.maxErrorBodyChars,
        )
    return TestApi(VndbApi(caller, VndbConfig(), settings, reporter), engine, reporter)
}

fun MockRequestHandleScope.jsonResponse(
    body: String,
    status: HttpStatusCode = HttpStatusCode.OK,
): HttpResponseData = respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

fun HttpRequestData.bodyJson(): JsonElement = Json.parseToJsonElement((body as TextContent).text)

/** The text of a file of `src/test/resources/fixtures/`. */
fun fixture(name: String): String = requireNotNull(TestApi::class.java.classLoader.getResource("fixtures/$name")) { "Missing fixture $name" }.readText()

/** The real client of the contract tests (`API-TEST-3`): the same code as the app, a test `User-Agent`. */
fun liveApi(): VndbApi = createVndbApi(createOkHttpClient(userAgent = "VNDBA-contract-test"), RecordingErrorReporter())

/** The token of the environment, or a skipped test (`API-TEST-4`). It is never printed or put in a message. */
fun requireToken(): String {
    val token = System.getenv("VNDB_TOKEN")
    assumeTrue("VNDB_TOKEN is not set", !token.isNullOrBlank())
    return token
}
