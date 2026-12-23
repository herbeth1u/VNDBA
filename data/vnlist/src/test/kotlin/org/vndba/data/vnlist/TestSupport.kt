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
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assume.assumeTrue
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.network.HttpCaller
import org.vndba.core.network.NetworkJson
import org.vndba.core.network.RetryPolicy
import org.vndba.core.network.TokenBucket
import org.vndba.core.network.createOkHttpClient
import org.vndba.data.vnlist.model.VnListSyncState
import org.vndba.data.vnlist.model.VnListSyncTrigger
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.VndbClientSettings
import org.vndba.support.vndbclient.createVndbApi
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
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

/**
 * Replaces the network of `vndbClientModule` by a [MockEngine] that answers with [handler] (`TEST-13`). Koin builds the
 * `VndbApi` over it, with the settings of the real module. It is loaded after the real module, which it overrides. The
 * client has the same `ContentNegotiation` as `createHttpClient`.
 */
fun fakeVndbModule(handler: MockRequestHandler): Module =
    module {
        single { MockEngine(handler) }
        single<ErrorReporter> { RecordingErrorReporter() }
        single {
            HttpClient(get<MockEngine>()) {
                expectSuccess = false
                followRedirects = false
                install(ContentNegotiation) { json(NetworkJson) }
            }
        }
        single {
            val settings = get<VndbClientSettings>()
            HttpCaller(
                client = get(),
                bucket = TokenBucket(settings.bucketCapacity, settings.bucketRefillInterval),
                retryPolicy = RetryPolicy(settings.maxRetries, settings.backoff, settings.maxRetryAfter),
                maxErrorBodyChars = settings.maxErrorBodyChars,
            )
        }
        // Not `singleOf`: it would ask Koin for the `Json`, which has a default value.
        single { VndbApi(get(), get(), get(), get()) }
    }

fun MockRequestHandleScope.jsonResponse(
    body: String,
    status: HttpStatusCode = HttpStatusCode.OK,
): HttpResponseData = respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

fun HttpRequestData.bodyJson(): JsonElement = Json.parseToJsonElement((body as TextContent).text)

/** The text of a file of `src/test/resources/fixtures/`. */
fun fixture(name: String): String = requireNotNull(RecordingErrorReporter::class.java.classLoader.getResource("fixtures/$name")) { "Missing fixture $name" }.readText()

/** The real client of the contract tests (`API-TEST-3`): the same code as the app, a test `User-Agent`. */
fun liveApi(): VndbApi = createVndbApi(createOkHttpClient(userAgent = "VNDBA-contract-test"), RecordingErrorReporter())

/** The token of the environment, or a skipped test (`API-TEST-4`). It is never printed or put in a message. */
fun requireToken(): String {
    val token = System.getenv("VNDB_TOKEN")
    assumeTrue("VNDB_TOKEN is not set", !token.isNullOrBlank())
    return token
}

/** A clock that the test moves. */
class MutableClock(
    var instant: Instant,
) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = instant
}

/** The first instant of the tests of the synchronisation. */
val SYNC_START: Instant = Instant.ofEpochSecond(1_800_000_000)

/** One entry of [FakeVndbList]. */
data class FakeListEntry(
    val id: Int,
    val lastmod: Long,
    val isPrivate: Boolean = false,
    val labels: List<Int> = emptyList(),
) {
    fun toJson(): String {
        val labelsJson = labels.joinToString(",") { """{"id":$it}""" }
        return """{"id":"v$id","added":1600000000,"lastmod":$lastmod,"labels":[$labelsJson],"vn":{"title":"VN $id"}}"""
    }
}

/** The entry [id] of a synthetic list, whose `lastmod` grows with the id. */
fun fakeEntry(id: Int): FakeListEntry = FakeListEntry(id, lastmod = 1_700_000_000L + id)

/** The synthetic list with the ids 1 to [count]. */
fun fakeEntries(count: Int): List<FakeListEntry> = (1..count).map(::fakeEntry)

/** The list of one account, as VNDB serves it: the labels, the filter by id, the two sorts and the pages. */
class FakeVndbList(
    @Volatile var entries: List<FakeListEntry>,
) {
    private val index = AtomicInteger()

    @Volatile
    var canReadPrivate = true

    /** Runs before the answer to the request number `index`, from 0. It can throw, suspend or change [entries]. */
    @Volatile
    var beforeAnswer: suspend (index: Int) -> Unit = {}

    /** The body to give to the request number `index` in place of the true one, or null. */
    @Volatile
    var replaceAnswer: (index: Int) -> String? = { null }

    /** Every request received, the ones that failed included: "labels", "recent <page>", "ids from <first or v..>". */
    val asked: MutableList<String> = CopyOnWriteArrayList()

    val handler: MockRequestHandler = { request ->
        val number = index.getAndIncrement()
        val answer = answerTo(request)
        beforeAnswer(number)
        jsonResponse(replaceAnswer(number) ?: answer())
    }

    /** Records [request] and returns the function that builds its body from the list as it then is. */
    private fun answerTo(request: HttpRequestData): () -> String {
        val path = request.url.encodedPath
        if (request.method == HttpMethod.Get && path == "/kana/ulist_labels") {
            asked += "labels"
            return { """{"labels":[${listOf(0, 1, 7).joinToString(",") { """{"id":$it,"private":false,"label":"L$it"}""" }}]}""" }
        }
        check(request.method == HttpMethod.Post && path == "/kana/ulist") { "Unexpected request: ${request.method.value} $path" }
        val body = request.bodyJson().jsonObject
        val page = body.getValue("page").jsonPrimitive.int
        val size = body.getValue("results").jsonPrimitive.int
        val filter = body.getValue("filters").jsonArray.map { it.jsonPrimitive.content }
        return when (val order = body.getValue("sort").jsonPrimitive.content to body.getValue("reverse").jsonPrimitive.boolean) {
            "lastmod" to true -> {
                check(filter.isEmpty()) { "Unexpected filter $filter" }
                asked += "recent $page"
                ({ pageOf(visible().sortedByDescending { it.lastmod }, page, size) })
            }

            "id" to false -> {
                check(filter.isEmpty() || filter.take(2) == listOf("id", ">")) { "Unexpected filter $filter" }
                val after = filter.lastOrNull()?.removePrefix("v")?.toInt()
                asked += "ids after ${after ?: "nothing"}"
                ({ pageOf(visible().filter { after == null || it.id > after }.sortedBy { it.id }, page, size) })
            }

            else -> {
                error("Unexpected sort $order")
            }
        }
    }

    private fun visible(): List<FakeListEntry> = entries.filter { canReadPrivate || !it.isPrivate }

    private fun pageOf(
        sorted: List<FakeListEntry>,
        page: Int,
        size: Int,
    ): String {
        val results = sorted.drop((page - 1) * size).take(size)
        return pageJson(results, more = sorted.size > page * size)
    }
}

/** The body of one page of `/ulist`. */
fun pageJson(
    entries: List<FakeListEntry>,
    more: Boolean,
): String = """{"results":[${entries.joinToString(",") { it.toJson() }}],"more":$more}"""

/**
 * The Repository that the real [vnListDataModule] builds, over fakes of its edges only: the list that VNDB holds, a
 * database in memory, the clock and the dispatchers (`TEST-13`). The delays of the rate limit are virtual when the
 * dispatcher is a test one. The test closes it, which closes the Koin application (`TEST-10`).
 */
internal class SyncHarness(
    entries: List<FakeListEntry>,
    dispatcher: CoroutineDispatcher,
    clockOf: (MutableClock) -> Clock = { it },
) : AutoCloseable {
    val list = FakeVndbList(entries)
    val clock = MutableClock(SYNC_START)
    val database = inMemoryListDatabase()
    private val application =
        koinApplication {
            allowOverride(true)
            modules(vnListDataModule)
            modules(
                fakeVndbModule(list.handler),
                module {
                    single { database.vnListDao() }
                    single<AppDispatchers> { TestAppDispatchers(dispatcher) }
                    single<Clock> { clockOf(clock) }
                },
            )
        }
    val local: VnListDatabaseDataSource = application.koin.get()
    val repository: VnListRepository = application.koin.get()

    suspend fun sync(
        trigger: VnListSyncTrigger = VnListSyncTrigger.Automatic,
        ownerId: String = "u1",
        storedReadPrivate: Boolean = list.canReadPrivate,
        refresh: suspend () -> Boolean = { list.canReadPrivate },
    ) = repository.sync(TEST_TOKEN, ownerId, storedReadPrivate, trigger, refresh)

    suspend fun state(): VnListSyncState = repository.syncState.first()

    suspend fun localIds(): List<Int> = local.entryIds().map { it.number }.sorted()

    fun advance(seconds: Long) {
        clock.instant = clock.instant.plusSeconds(seconds)
    }

    /** The requests that [block] sends. */
    suspend fun requestsOf(block: suspend () -> Unit): List<String> {
        val before = list.asked.size
        block()
        return list.asked.drop(before)
    }

    /** The connection is lost at the request number [offset] from now, from 0, and is back for the next one. */
    fun loseConnectionAt(offset: Int) {
        val lost = list.asked.size + offset
        list.beforeAnswer = { if (it == lost) throw IOException("offline") }
    }

    override fun close() {
        application.close()
        database.close()
    }
}
