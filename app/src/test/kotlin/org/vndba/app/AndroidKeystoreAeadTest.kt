package org.vndba.app

import com.google.crypto.tink.Aead
import com.google.crypto.tink.integration.android.AndroidKeystore
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.security.GeneralSecurityException
import java.security.InvalidKeyException

/**
 * The rules of [AndroidKeystoreAead] around the key. The Android Keystore does not exist on the JVM, so the static
 * functions of Tink are mocked (`TEST-12`) over [key], and the real Keystore is checked on the emulator.
 */
class AndroidKeystoreAeadTest {
    /** What the Keystore holds under the alias, or null. */
    private var key: Aead? = null
    private val cipher = AndroidKeystoreAead()

    @Before
    fun setUp() {
        mockkStatic(AndroidKeystore::class)
        every { AndroidKeystore.hasKey(ALIAS) } answers { key != null }
        every { AndroidKeystore.generateNewAes256GcmKey(ALIAS) } answers { key = ReversingAead() }
        every { AndroidKeystore.deleteKey(ALIAS) } answers { key = null }
        every { AndroidKeystore.getAead(ALIAS) } answers { key ?: throw InvalidKeyException("no key") }
    }

    @After
    fun tearDown() = unmockkStatic(AndroidKeystore::class)

    @Test
    fun creatingTheCipherDoesNotTouchTheKeystore() {
        AndroidKeystoreAead()

        verify(exactly = 0) { AndroidKeystore.hasKey(any()) }
        verify(exactly = 0) { AndroidKeystore.getAead(any()) }
        verify(exactly = 0) { AndroidKeystore.generateNewAes256GcmKey(any()) }
    }

    @Test
    fun theFirstEncryptionCreatesTheKeyAndTheLaterCallsReuseIt() {
        val sealed = cipher.encrypt(PLAIN, ASSOCIATED)

        assertArrayEquals(PLAIN, cipher.decrypt(sealed, ASSOCIATED))
        cipher.encrypt(PLAIN, ASSOCIATED)
        verify(exactly = 1) { AndroidKeystore.generateNewAes256GcmKey(ALIAS) }
        verify(exactly = 1) { AndroidKeystore.getAead(ALIAS) }
    }

    @Test
    fun aKeyThatExistsIsKept() {
        key = ReversingAead()
        val sealed = cipher.encrypt(PLAIN, ASSOCIATED)

        // A new process: another instance reads the same key.
        assertArrayEquals(PLAIN, AndroidKeystoreAead().decrypt(sealed, ASSOCIATED))
        verify(exactly = 0) { AndroidKeystore.generateNewAes256GcmKey(any()) }
        verify(exactly = 0) { AndroidKeystore.deleteKey(any()) }
    }

    @Test
    fun aDecryptionWithoutAKeyFailsAndCreatesNone() {
        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(PLAIN, ASSOCIATED) }

        verify(exactly = 0) { AndroidKeystore.generateNewAes256GcmKey(any()) }
    }

    @Test
    fun anEncryptionReplacesAKeyThatIsNoLongerValid() {
        key = FailingAead(InvalidKeyException("invalidated"))

        val sealed = cipher.encrypt(PLAIN, ASSOCIATED)

        assertArrayEquals(PLAIN, cipher.decrypt(sealed, ASSOCIATED))
        verify(exactly = 1) { AndroidKeystore.deleteKey(ALIAS) }
        verify(exactly = 1) { AndroidKeystore.generateNewAes256GcmKey(ALIAS) }
    }

    @Test
    fun aDecryptionNeverReplacesTheKey() {
        key = FailingAead(InvalidKeyException("invalidated"))

        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(PLAIN, ASSOCIATED) }

        verify(exactly = 0) { AndroidKeystore.deleteKey(any()) }
        verify(exactly = 0) { AndroidKeystore.generateNewAes256GcmKey(any()) }
    }

    /** SEC-2: a failure reaches a report, so it says its kind and nothing else. An unchecked one is wrapped as well. */
    @Test
    fun aFailureSaysItsKindOnly() {
        key = FailingAead(IllegalStateException("plaintext"))

        listOf<() -> ByteArray>(
            { cipher.encrypt(PLAIN, ASSOCIATED) },
            { cipher.decrypt(PLAIN, ASSOCIATED) },
        ).forEach { call ->
            val failure = assertThrows(GeneralSecurityException::class.java) { call() }
            assertEquals("IllegalStateException", failure.message)
            assertNull(failure.cause)
        }
    }

    /** Not a cipher: it only has to give the input back. */
    private class ReversingAead : Aead {
        override fun encrypt(
            plaintext: ByteArray,
            associatedData: ByteArray?,
        ): ByteArray = plaintext.reversedArray()

        override fun decrypt(
            ciphertext: ByteArray,
            associatedData: ByteArray?,
        ): ByteArray = ciphertext.reversedArray()
    }

    private class FailingAead(
        private val failure: Exception,
    ) : Aead {
        override fun encrypt(
            plaintext: ByteArray,
            associatedData: ByteArray?,
        ): ByteArray = throw failure

        override fun decrypt(
            ciphertext: ByteArray,
            associatedData: ByteArray?,
        ): ByteArray = throw failure
    }

    private companion object {
        const val ALIAS = AndroidKeystoreAead.KEY_ALIAS
        val PLAIN = byteArrayOf(1, 2, 3)
        val ASSOCIATED = "session.preferences_pb".encodeToByteArray()
    }
}
