package org.vndba.support.vndbclient

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.Koin
import org.koin.core.KoinApplication
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.network.HttpLogSink
import org.vndba.core.network.createOkHttpClient
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.time.Duration

class VndbClientModuleTest {
    private class FakeAppInfo(
        override val isDebug: Boolean = false,
        override val versionName: String = "5.0.0",
        override val dataStoreDirectory: File = File(System.getProperty("java.io.tmpdir"), "vndba-fake-datastore"),
    ) : AppInfo

    private val servers = mutableListOf<MockWebServer>()
    private val apps = mutableListOf<KoinApplication>()
    private val logged = CopyOnWriteArrayList<String>()
    private val token = "SECRETTOKEN123"

    @After
    fun cleanUp() {
        // `vndbClientModule` is one shared `Module`: closing the application drops the singletons it cached, so that
        // the next test builds its own (a module instance keeps its singletons across applications until then).
        apps.forEach { it.close() }
        servers.forEach { it.close() }
    }

    private fun server(vararg responses: MockResponse): MockWebServer =
        MockWebServer().apply {
            responses.forEach { enqueue(it) }
            start()
            servers += this
        }

    private fun koin(
        info: AppInfo = FakeAppInfo(),
        config: VndbConfig? = null,
        namedClient: OkHttpClient? = null,
    ): Koin =
        koinApplication {
            modules(
                vndbClientModule,
                module {
                    single<AppInfo> { info }
                    single<ErrorReporter> { RecordingErrorReporter() }
                    single<HttpLogSink> { HttpLogSink { logged += it } }
                    if (config != null) single { config }
                    namedClient?.let { client -> single<OkHttpClient>(named(VNDB_OKHTTP_CLIENT)) { client } }
                },
            )
        }.also { apps += it }.koin

    @Test
    fun userAgentIsVndbaSlashVersionName() {
        val server = server()
        server.enqueue(
            MockResponse
                .Builder()
                .code(200)
                .body("ok")
                .build(),
        )
        val named = koin(FakeAppInfo(versionName = "5.0.0")).get<OkHttpClient>(named(VNDB_OKHTTP_CLIENT))
        // The production client refuses cleartext (`SEC-3`): the test rebuilds it with the same interceptors.
        val cleartext = named.newBuilder().connectionSpecs(listOf(ConnectionSpec.CLEARTEXT)).build()
        cleartext
            .newCall(
                okhttp3.Request
                    .Builder()
                    .url(server.url("/"))
                    .build(),
            ).execute()
            .close()
        assertEquals("VNDBA/5.0.0", server.takeRequest(2, TimeUnit.SECONDS)!!.headers["User-Agent"])
    }

    @Test
    fun theModuleMakesNoRequestWhenResolved() {
        val server = server()
        val koin = koin(config = VndbConfig(server.url("/kana").toString().trimEnd('/')))
        koin.get<VndbApi>()
        koin.get<OkHttpClient>(named(VNDB_OKHTTP_CLIENT))
        koin.get<VndbClientSettings>()
        assertEquals(0, server.requestCount)
    }

    @Test
    fun resolvesVndbApiWithAFakeAppInfoAndAFakeErrorReporter() {
        val api = koin().get<VndbApi>()
        assertEquals(VndbClientSettings(), api.settings)
    }

    @Test
    fun theNamedClientIsRegisteredUnderTheNameVndb() {
        assertEquals("vndb", VNDB_OKHTTP_CLIENT)
        val koin = koin()
        assertNotNull(koin.get<OkHttpClient>(named("vndb")))
        assertNull("the client must not be bound without its name", koin.getOrNull<OkHttpClient>())
    }

    @Test
    fun theNamedClientHasNoCallTimeout() {
        assertEquals(0, koin().get<OkHttpClient>(named(VNDB_OKHTTP_CLIENT)).callTimeoutMillis)
    }

    @Test
    fun defaultsAreBoundUntilTheRemoteConfigurationExists() {
        val koin = koin()
        assertEquals(VndbConfig(), koin.get<VndbConfig>())
        assertEquals(VndbClientSettings(), koin.get<VndbClientSettings>())
    }

    /** A debug call on a real server: the named client is replaced by one that accepts cleartext (tests only). */
    private fun callLogged(info: AppInfo): Throwable? {
        val server =
            server(
                MockResponse
                    .Builder()
                    .code(200)
                    .addHeader("Content-Type", "application/json")
                    .body(EMPTY_PAGE)
                    .build(),
            )
        val cleartext =
            createOkHttpClient(
                userAgent = "VNDBA/test",
                callTimeout = Duration.ZERO,
                connectionSpecs = listOf(ConnectionSpec.CLEARTEXT),
            )
        val koin = koin(info, VndbConfig(server.url("/kana").toString().trimEnd('/')), cleartext)
        val failure =
            runBlocking {
                runCatching { koin.get<VndbApi>().query<JsonObject>(vnQuery(SAMPLE_FIELDS), VndbAuth.Token(token)) }
            }.exceptionOrNull()
        // Closed at once: the module is shared, and the next call of the test must build its own singletons.
        apps.removeLast().close()
        return failure
    }

    @Test
    fun loggingIsInstalledOnlyInDebug() {
        callLogged(FakeAppInfo(isDebug = false)).let { assertNull("cause: ${it?.cause?.stackTraceToString()?.take(2500)}", it) }
        assertTrue("a release build logs nothing: $logged", logged.isEmpty())

        callLogged(FakeAppInfo(isDebug = true)).let { assertNull("cause: ${it?.cause?.stackTraceToString()?.take(2500)}", it) }
        assertFalse("a debug build logs the request", logged.isEmpty())
        logged.forEach { assertFalse("'$it' holds the token", it.contains(token)) }
    }

    @Test
    fun loggingLevelIsHeaders() {
        assertNull(callLogged(FakeAppInfo(isDebug = true)))
        val text = logged.joinToString("\n")
        assertTrue("the headers are logged: $text", text.contains("COMMON HEADERS"))
        assertTrue("the token is masked: $text", text.contains("Authorization: ***"))
    }
}
