package org.vndba.data.session

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.google.crypto.tink.Aead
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
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assume.assumeTrue
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.network.HttpCaller
import org.vndba.core.network.NetworkJson
import org.vndba.core.network.RetryPolicy
import org.vndba.core.network.TokenBucket
import org.vndba.core.network.createOkHttpClient
import org.vndba.data.session.datastore.SessionDataStoreDataSource
import org.vndba.data.session.datastore.createSessionDataStore
import org.vndba.data.session.remote.SessionRemoteDataSource
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.VndbClientSettings
import org.vndba.support.vndbclient.VndbConfig
import org.vndba.support.vndbclient.createVndbApi
import java.io.File
import java.nio.file.Files
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.coroutines.ContinuationInterceptor

/** Made up, in the shape of a VNDB token: never the value of `VNDB_TOKEN`, never a token that was issued. */
const val TEST_TOKEN = "tttt-sssss-rrrrr-qqqq-ppppp-ooooo-nnnn"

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

/** The text of a file of `src/test/resources/fixtures/`. */
fun fixture(name: String): String = requireNotNull(TestApi::class.java.classLoader.getResource("fixtures/$name")) { "Missing fixture $name" }.readText()

/**
 * An [Aead] of `javax.crypto` in place of the Android Keystore: AES-256 in GCM mode, a random nonce in front of the
 * ciphertext. Two instances have two keys, so one cannot read the file of the other.
 */
class SoftwareAead(
    private val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(KEY_BITS) }.generateKey(),
) : Aead {
    var encryptions = 0
        private set
    var decryptions = 0
        private set

    /** Makes every later [encrypt] fail. */
    var failEncryption = false

    override fun encrypt(
        plaintext: ByteArray,
        associatedData: ByteArray?,
    ): ByteArray {
        encryptions++
        if (failEncryption) throw GeneralSecurityException("test")
        val nonce = ByteArray(NONCE_BYTES).also { SecureRandom().nextBytes(it) }
        return nonce + cipher(Cipher.ENCRYPT_MODE, nonce, associatedData).doFinal(plaintext)
    }

    override fun decrypt(
        ciphertext: ByteArray,
        associatedData: ByteArray?,
    ): ByteArray {
        decryptions++
        if (ciphertext.size < NONCE_BYTES) throw GeneralSecurityException("The ciphertext is too short")
        val nonce = ciphertext.copyOf(NONCE_BYTES)
        return cipher(Cipher.DECRYPT_MODE, nonce, associatedData)
            .doFinal(ciphertext, NONCE_BYTES, ciphertext.size - NONCE_BYTES)
    }

    private fun cipher(
        mode: Int,
        nonce: ByteArray,
        associatedData: ByteArray?,
    ): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, key, GCMParameterSpec(TAG_BITS, nonce))
            associatedData?.let { updateAAD(it) }
        }

    private companion object {
        const val KEY_BITS = 256
        const val TAG_BITS = 128
        const val NONCE_BYTES = 12
    }
}

fun newTemporaryDirectory(): File = Files.createTempDirectory("vndba-session").toFile()

/** The scope of one store, on the scheduler of the test. [closeStore] ends it. */
@OptIn(ExperimentalCoroutinesApi::class)
fun TestScope.newStoreScope(): CoroutineScope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + SupervisorJob())

/** Ends the store of this scope as a process death does: DataStore allows a second store on a file only after that. */
suspend fun CoroutineScope.closeStore() = coroutineContext.job.cancelAndJoin()

fun newSessionStore(
    directory: File,
    scope: CoroutineScope,
    aead: Aead = SoftwareAead(),
    onCorruption: (CorruptionException) -> Unit = {},
): DataStore<Preferences> = createSessionDataStore(directory, scope, aead, onCorruption)

internal fun newDataSource(
    directory: File,
    scope: CoroutineScope,
    aead: Aead = SoftwareAead(),
    onCorruption: (CorruptionException) -> Unit = {},
): SessionDataStoreDataSource = SessionDataStoreDataSource(newSessionStore(directory, scope, aead, onCorruption))

/** Both dispatchers are the one of the test. */
class TestAppDispatchers(
    dispatcher: CoroutineDispatcher,
) : AppDispatchers {
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}

/** A Repository over one store of [scope]. A corruption is reported as `sessionDataModule` does it. */
@Suppress("LongParameterList") // The last three have a default: a test names only the double that it checks.
fun newRepository(
    api: TestApi,
    directory: File,
    scope: CoroutineScope,
    aead: Aead = SoftwareAead(),
    reporter: ErrorReporter = RecordingErrorReporter(),
    dispatchers: AppDispatchers = TestAppDispatchers(scope.coroutineContext[ContinuationInterceptor] as CoroutineDispatcher),
): SessionRepository =
    SessionRepository(
        SessionRemoteDataSource(api.api),
        newDataSource(directory, scope, aead) { scope.launch { reporter.capture(it) } },
        dispatchers,
    )

/** The real client of the contract tests (`API-TEST-3`): the same code as the app, a test `User-Agent`. */
fun liveApi(): VndbApi = createVndbApi(createOkHttpClient(userAgent = "VNDBA-contract-test"), RecordingErrorReporter())

/** The token of the environment, or a skipped test (`API-TEST-4`). It is never printed or put in a message. */
fun requireToken(): String {
    val token = System.getenv("VNDB_TOKEN")
    assumeTrue("VNDB_TOKEN is not set", !token.isNullOrBlank())
    return token
}
