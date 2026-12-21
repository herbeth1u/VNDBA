package org.vndba.data.vndetails

import androidx.room3.Room
import androidx.room3.useReaderConnection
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
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.network.HttpCaller
import org.vndba.core.network.NetworkJson
import org.vndba.core.network.RetryPolicy
import org.vndba.core.network.TokenBucket
import org.vndba.core.network.createOkHttpClient
import org.vndba.data.vndetails.database.VnDetailsDatabaseDataSource
import org.vndba.data.vndetails.remote.VnDetailsRemoteDataSource
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.VndbClientSettings
import org.vndba.support.vndbclient.VndbConfig
import org.vndba.support.vndbclient.createVndbApi
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.coroutines.CoroutineContext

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

/** A clock that the test moves. */
class MutableClock(
    var now: Instant,
) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = now
}

/** The instant of the fixed clock of the cache tests, plus half a second to check the truncation to the second. */
val CACHE_EPOCH: Instant = Instant.ofEpochSecond(1_700_000_000L, 500_000_000L)

/**
 * The Repository of the details over the in-memory database of the module, a clock that the test moves, a recording
 * `ErrorReporter` and a `MockEngine` that answers with [respond]. The caller closes it.
 */
class DetailsHarness(
    dispatcher: CoroutineDispatcher,
    var respond: MockRequestHandler = { error("This test must not send a request") },
) {
    val clock = MutableClock(CACHE_EPOCH)
    val reporter = RecordingErrorReporter()
    val database: DetailsTestDatabase =
        Room
            .inMemoryDatabaseBuilder<DetailsTestDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
    val dao: VnDetailsDao = database.vnDetailsDao()
    val api: TestApi = testApi { request -> respond(this, request) }
    val repository =
        VnDetailsRepository(
            VnDetailsRemoteDataSource(api.api),
            VnDetailsDatabaseDataSource(dao, clock),
            TestAppDispatchers(dispatcher),
            reporter,
        )

    fun close() = database.close()

    /** The first column of the first row of [sql], for the checks that the DAO has no function for. */
    suspend fun scalar(sql: String): Long =
        database.useReaderConnection { connection ->
            connection.usePrepared(sql) {
                it.step()
                it.getLong(0)
            }
        }

    suspend fun blobCount(): Long = scalar("SELECT COUNT(*) FROM vn_details_blob")

    suspend fun accessCount(): Long = scalar("SELECT COUNT(*) FROM vn_details_access")
}
