package org.vndba.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.crypto.tink.integration.android.AndroidKeystore
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.vndba.core.uitesting.MinSdkTest
import java.security.GeneralSecurityException

/** [AndroidKeystoreAead] on the real Android Keystore, which `AndroidKeystoreAeadTest` replaces by a mock. */
@MinSdkTest
@RunWith(AndroidJUnit4::class)
class AndroidKeystoreAeadDeviceTest {
    private val plaintext = "a text to encrypt".encodeToByteArray()
    private val associatedData = "a file name".encodeToByteArray()

    @Test
    fun aSecondInstanceDecryptsWhatTheFirstEncrypted() {
        val ciphertext = AndroidKeystoreAead().encrypt(plaintext, associatedData)

        assertArrayEquals(plaintext, AndroidKeystoreAead().decrypt(ciphertext, associatedData))
        assertThrows(GeneralSecurityException::class.java) {
            AndroidKeystoreAead().decrypt(ciphertext, "another file name".encodeToByteArray())
        }
    }

    @Test
    fun aDeletedKeyGivesAGeneralSecurityException() {
        val ciphertext = AndroidKeystoreAead().encrypt(plaintext, associatedData)
        AndroidKeystore.deleteKey(AndroidKeystoreAead.KEY_ALIAS)

        val aead = AndroidKeystoreAead()
        assertThrows(GeneralSecurityException::class.java) { aead.decrypt(ciphertext, associatedData) }

        assertArrayEquals(plaintext, aead.decrypt(aead.encrypt(plaintext, associatedData), associatedData))
    }
}
