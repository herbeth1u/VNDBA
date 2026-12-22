package org.vndba.app

import com.google.crypto.tink.Aead
import com.google.crypto.tink.integration.android.AndroidKeystore
import java.security.GeneralSecurityException
import java.security.InvalidKeyException

/**
 * The [Aead] of the session file: AES-256 in GCM mode with a key that never leaves the Android Keystore (`SEC-1`).
 * The constructor does nothing. The key is read on the first call, and only [encrypt] creates it.
 */
class AndroidKeystoreAead : Aead {
    private var cached: Aead? = null

    /** A key that is no longer valid is replaced. That loses nothing: every write encrypts the whole file again. */
    @Synchronized
    override fun encrypt(
        plaintext: ByteArray,
        associatedData: ByteArray?,
    ): ByteArray =
        wrapping {
            try {
                aead(createKey = true).encrypt(plaintext, associatedData)
            } catch (_: InvalidKeyException) {
                AndroidKeystore.deleteKey(KEY_ALIAS)
                cached = null
                aead(createKey = true).encrypt(plaintext, associatedData)
            }
        }

    @Synchronized
    override fun decrypt(
        ciphertext: ByteArray,
        associatedData: ByteArray?,
    ): ByteArray = wrapping { aead(createKey = false).decrypt(ciphertext, associatedData) }

    private fun aead(createKey: Boolean): Aead =
        cached ?: run {
            if (createKey && !AndroidKeystore.hasKey(KEY_ALIAS)) AndroidKeystore.generateNewAes256GcmKey(KEY_ALIAS)
            AndroidKeystore.getAead(KEY_ALIAS).also { cached = it }
        }

    /** The message is the class name of the failure only, so no byte of the input reaches a report (`SEC-2`). */
    @Suppress("TooGenericExceptionCaught", "SwallowedException") // The Keystore also throws unchecked exceptions.
    private inline fun <T> wrapping(block: () -> T): T =
        try {
            block()
        } catch (e: Exception) {
            throw GeneralSecurityException(e.javaClass.simpleName)
        }

    internal companion object {
        const val KEY_ALIAS: String = "vndba_session_key"
    }
}
