package org.vndba.core.logging.posthog

import com.posthog.PostHog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.Assert.assertTrue
import org.junit.rules.ExternalResource
import org.junit.rules.TemporaryFolder
import org.koin.core.KoinApplication
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.Analytics
import org.vndba.core.logging.FeatureFlagReader
import org.vndba.core.logging.TelemetrySettings
import org.vndba.core.testing.FakeAppInfo
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The same in every test: PostHog keeps the first identifier that it gets in the memory of its shared instance, and the
 * test classes share one process.
 */
internal const val ANONYMOUS_ID = "3f0a1c52-7d0e-4b7e-9a51-0c8d5a1f2b34"

internal const val EVENTS_PATH = "/i/v1/analytics/events"
internal const val CONFIG_PATH = "/array/phc_test/config"
internal const val FLAGS_PATH = "/flags/"

/** What the project answers when "Exception autocapture" is on. With `{}`, PostHog removes its crash handler. */
internal const val AUTOCAPTURE_ON = """{"errorTracking":{"autocaptureExceptions":true}}"""

/** A limit, not an assertion on time (`TEST-11`). */
private val WAIT_LIMIT = 10.seconds

/** Waits until [condition] is true, and fails with [what] when it never is. */
internal suspend fun waitUntil(
    what: String,
    condition: () -> Boolean,
) {
    val reached =
        withTimeoutOrNull(WAIT_LIMIT) {
            while (!condition()) delay(5.milliseconds)
            true
        }
    assertTrue("Never happened: $what", reached == true)
}

/** Settings that a test changes. [beforeEachRead] can throw or never return. */
internal class FakeTelemetrySettings : TelemetrySettings {
    @Volatile var consentGranted = false

    @Volatile var sampleRate = 1.0

    @Volatile var messageChars = 300

    @Volatile var errorsPerProcess = 1000

    @Volatile var id = ANONYMOUS_ID

    @Volatile var beforeEachRead: suspend () -> Unit = {}

    override suspend fun isConsentGranted(): Boolean = read { consentGranted }

    override suspend fun errorSampleRate(): Double = read { sampleRate }

    override suspend fun maxMessageChars(): Int = read { messageChars }

    override suspend fun maxErrorsPerProcess(): Int = read { errorsPerProcess }

    override suspend fun anonymousId(): String = read { id }

    private suspend fun <T> read(value: () -> T): T {
        beforeEachRead()
        return value()
    }
}

/** What the server received. [body] is empty for a `GET`. */
internal class Received(
    val method: String,
    val path: String,
    val authorization: String?,
    val encoding: String?,
    val body: String,
)

/** A local server in place of PostHog. Each answer can be replaced, and [requests] keeps what arrived. */
internal class FakePostHogServer {
    private val server = MockWebServer()

    val requests = CopyOnWriteArrayList<Received>()

    @Volatile var config: () -> MockResponse = { answer("{}") }

    @Volatile var flags: () -> MockResponse = { answer("""{"flags":{}}""") }

    @Volatile var events: () -> MockResponse = { answer("""{"results":{}}""") }

    init {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.url.encodedPath
                    requests +=
                        Received(
                            method = request.method,
                            path = path,
                            authorization = request.headers["Authorization"],
                            encoding = request.headers["Content-Encoding"],
                            body = request.body?.utf8().orEmpty(),
                        )
                    return when (path) {
                        CONFIG_PATH -> config()
                        FLAGS_PATH -> flags()
                        EVENTS_PATH -> events()
                        else -> answer("{}", code = 404)
                    }
                }
            }
        server.start()
    }

    val host: String = server.url("/").toString().removeSuffix("/")

    fun count(path: String): Int = requests.count { it.path == path }

    /** Every event received, in order. */
    fun receivedEvents(): List<JsonObject> =
        requests.filter { it.path == EVENTS_PATH }.flatMap { request ->
            Json
                .parseToJsonElement(request.body)
                .jsonObject
                .getValue("batch")
                .jsonArray
                .map { it.jsonObject }
        }

    fun close() = server.close()

    companion object {
        fun answer(
            body: String,
            code: Int = 200,
        ): MockResponse =
            MockResponse
                .Builder()
                .code(code)
                .addHeader("Content-Type", "application/json")
                .body(body)
                .build()
    }
}

internal val JsonObject.name: String get() = getValue("event").jsonPrimitive.content

internal val JsonObject.properties: JsonObject get() = getValue("properties").jsonObject

/** The messages of the whole chain of causes. */
internal val JsonObject.messages: List<String>
    get() = properties.getValue("\$exception_list").jsonArray.mapNotNull { it.jsonObject["value"]?.jsonPrimitive?.content }

/**
 * The real module of PostHog over a [FakePostHogServer], in a folder of its own. After each test PostHog is stopped by a
 * refusal, and the crash handler of before is back.
 */
internal class PostHogTestRule : ExternalResource() {
    private val folder = TemporaryFolder()
    private val applications = mutableListOf<KoinApplication>()
    private val servers = mutableListOf<FakePostHogServer>()
    private var handlerOfBefore: Thread.UncaughtExceptionHandler? = null

    val settings = FakeTelemetrySettings()

    lateinit var server: FakePostHogServer
        private set

    lateinit var analytics: Analytics
        private set

    lateinit var flagReader: FeatureFlagReader
        private set

    val queue: File get() = File(folder.root, "ph-queue")

    override fun before() {
        folder.create()
        handlerOfBefore = Thread.getDefaultUncaughtExceptionHandler()
        startServer()
        startApplication()
    }

    override fun after() {
        runBlocking {
            settings.beforeEachRead = {}
            refuse()
        }
        // For a test that failed half way: the next one must find PostHog stopped.
        PostHog.close()
        applications.forEach { it.close() }
        servers.forEach { it.close() }
        Thread.setDefaultUncaughtExceptionHandler(handlerOfBefore)
        folder.delete()
    }

    /** A server at a new address. The applications created later use it. */
    fun startServer() {
        server = FakePostHogServer().also { servers += it }
    }

    /** A new life of the application, on the same folder. */
    fun startApplication(
        isDebug: Boolean = false,
        drainTimeout: Duration = WAIT_LIMIT,
    ) {
        // The definitions of the module are shared by every application that loads it (`TEST-10`).
        applications.forEach { it.close() }
        applications.clear()
        val application =
            koinApplication {
                allowOverride(true)
                modules(postHogModule)
                modules(
                    module {
                        single { PostHogOptions(token = "phc_test", host = server.host, drainTimeout = drainTimeout) }
                        single<AppInfo> { FakeAppInfo(isDebug = isDebug, noBackupDirectory = folder.root) }
                        single<AppDispatchers> {
                            object : AppDispatchers {
                                override val io = Dispatchers.IO
                                override val default = Dispatchers.Default
                            }
                        }
                        single<TelemetrySettings> { settings }
                        // The factory of the app refuses clear text.
                        single(named(POSTHOG_OKHTTP_CLIENT)) { OkHttpClient() }
                    },
                )
            }
        applications += application
        analytics = application.koin.get()
        flagReader = application.koin.get()
    }

    suspend fun accept() {
        settings.consentGranted = true
        analytics.reload()
    }

    suspend fun refuse() {
        settings.consentGranted = false
        analytics.reload()
    }

    fun storedEvents(): List<File> = queue.walkTopDown().filter { it.name.endsWith(".event") }.toList()

    /**
     * Captures [throwable] and waits until it is on the disk. PostHog writes on its own thread, and a stop only sends what
     * is written.
     */
    suspend fun captureAndStore(throwable: Throwable) {
        val before = storedEvents().size
        analytics.capture(throwable)
        waitUntil("the event is stored") { storedEvents().size > before }
    }
}
