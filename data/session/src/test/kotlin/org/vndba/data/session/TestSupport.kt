package org.vndba.data.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.google.crypto.tink.Aead
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.koin.core.Koin
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.testing.FakeAppInfo
import org.vndba.core.testing.TestAppDispatchers
import org.vndba.data.session.datastore.createSessionDataStore
import org.vndba.support.vndbtesting.FakeVndbServer
import java.io.File
import java.nio.file.Files
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Made up, in the shape of a VNDB token: never the value of `VNDB_TOKEN`, never a token that was issued. */
const val TEST_TOKEN = "tttt-sssss-rrrrr-qqqq-ppppp-ooooo-nnnn"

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

/** A raw store on the file of the session. DataStore allows one store on a file at a time. */
fun newSessionStore(
    directory: File,
    scope: CoroutineScope,
    aead: Aead = SoftwareAead(),
): DataStore<Preferences> = createSessionDataStore(directory, scope, aead, onCorruption = {})

/**
 * One life of the app: the classes that the real [sessionDataModule] builds on the file of [directory] (`TEST-13`). At
 * the end the application is closed (`TEST-10`), and the store ends as the death of the process does.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal suspend fun <T> TestScope.sessionLife(
    directory: File,
    aead: Aead,
    reporter: ErrorReporter,
    server: FakeVndbServer = FakeVndbServer(),
    block: suspend (Koin) -> T,
): T {
    val dispatchers = TestAppDispatchers(UnconfinedTestDispatcher(testScheduler))
    val edges = listOf(server.module, module { single<ErrorReporter> { reporter } })
    return sessionLife(directory, aead, edges, dispatchers, block)
}

/**
 * The same over any [edges], which give the network and the `ErrorReporter`. A contract test needs it: the real network
 * waits for real time, not for a scheduler.
 */
internal suspend fun <T> sessionLife(
    directory: File,
    aead: Aead,
    edges: List<Module>,
    dispatchers: AppDispatchers,
    block: suspend (Koin) -> T,
): T {
    val storeScope = CoroutineScope(dispatchers.io + SupervisorJob())
    val application =
        koinApplication {
            modules(sessionDataModule)
            modules(edges)
            modules(
                module {
                    single<AppInfo> { FakeAppInfo(dataStoreDirectory = directory) }
                    single<AppDispatchers> { dispatchers }
                    single<Aead> { aead }
                    single<CoroutineScope>(named(SESSION_STORE_SCOPE)) { storeScope }
                },
            )
        }
    return try {
        block(application.koin)
    } finally {
        application.close()
        storeScope.closeStore()
    }
}
