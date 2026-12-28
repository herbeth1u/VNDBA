package org.vndba.data.vnlist

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.koin.core.Koin
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.dsl.onClose
import org.vndba.core.common.AppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.testing.FakeAppInfo
import org.vndba.core.testing.MutableClock
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import org.vndba.core.testing.bodyJson
import org.vndba.core.testing.jsonResponse
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.vnlist.model.VnListSyncAges
import org.vndba.data.vnlist.model.VnListSyncState
import org.vndba.data.vnlist.model.VnListSyncTrigger
import org.vndba.support.vndbtesting.FakeVndbServer
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.time.Clock
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

/** The token of the tests. It is made up: no real token is ever written in the repository (`SEC-2`). */
const val TEST_TOKEN: String = "test-token-value"

/** The small database of the module, in memory, with the bundled driver (ARCH-DATA-5). The caller closes it. */
fun inMemoryListDatabase(): ListTestDatabase =
    Room
        .inMemoryDatabaseBuilder<ListTestDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()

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

/** The defaults of the remote configuration. */
internal val DEFAULT_AGES = VnListSyncAges(fresh = 300, fullRead = 86_400)

/** What the definitions of the stored sort and filters ask for, over the file of [directory]. */
private fun criteriaEdges(
    directory: File,
    storeScope: CoroutineScope,
    userPreferences: MutableStateFlow<UserPreferences>,
): Module =
    module {
        single<AppInfo> { FakeAppInfo(dataStoreDirectory = directory) }
        single<CoroutineScope>(named(VNLIST_STORE_SCOPE)) { storeScope }
        single { mockk<PreferencesRepository> { every { preferences } returns userPreferences } }
    }

/** One life of the app on the files of [directory]. At the end the application and the stores are closed (`TEST-10`). */
@OptIn(ExperimentalCoroutinesApi::class)
internal suspend fun <T> TestScope.criteriaLife(
    directory: File,
    preferences: MutableStateFlow<UserPreferences> = MutableStateFlow(UserPreferences.Default),
    reporter: ErrorReporter = RecordingErrorReporter(),
    block: suspend (Koin) -> T,
): T {
    val dispatchers = TestAppDispatchers(UnconfinedTestDispatcher(testScheduler))
    val storeScope = CoroutineScope(dispatchers.io + SupervisorJob())
    val application =
        koinApplication {
            modules(vnListDataModule)
            modules(
                FakeVndbServer(errorReporter = reporter).module,
                criteriaEdges(directory, storeScope, preferences),
                module {
                    single { inMemoryListDatabase() } onClose { it?.close() }
                    single { get<ListTestDatabase>().vnListDao() }
                    single<AppDispatchers> { dispatchers }
                    single<Clock> { MutableClock(SYNC_START) }
                },
            )
        }
    return try {
        block(application.koin)
    } finally {
        application.close()
        storeScope.coroutineContext.job.cancelAndJoin()
    }
}

/**
 * The Repository that the real [vnListDataModule] builds, over fakes of its edges only: the list that VNDB holds, a
 * database in memory, a temporary directory, the clock and the dispatchers (`TEST-13`). The delays of the rate limit are
 * virtual when the dispatcher is a test one. The test closes it, which closes the Koin application (`TEST-10`).
 */
internal class SyncHarness(
    entries: List<FakeListEntry>,
    dispatcher: CoroutineDispatcher,
    daoOf: (VnListDao) -> VnListDao = { it },
) : AutoCloseable {
    val list = FakeVndbList(entries)
    private val server = FakeVndbServer(answer = list.handler)
    val clock = MutableClock(SYNC_START)
    val database = inMemoryListDatabase()
    private val directory = Files.createTempDirectory("vndba-vnlist").toFile()
    private val storeScope = CoroutineScope(dispatcher + SupervisorJob())
    private val application =
        koinApplication {
            allowOverride(true)
            modules(vnListDataModule)
            modules(
                server.module,
                criteriaEdges(directory, storeScope, MutableStateFlow(UserPreferences.Default)),
                module {
                    single { daoOf(database.vnListDao()) }
                    single<AppDispatchers> { TestAppDispatchers(dispatcher) }
                    single<Clock> { clock }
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
    ) = repository.sync(TEST_TOKEN, ownerId, storedReadPrivate, trigger, DEFAULT_AGES, refresh)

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
        storeScope.cancel()
        directory.deleteRecursively()
    }
}
