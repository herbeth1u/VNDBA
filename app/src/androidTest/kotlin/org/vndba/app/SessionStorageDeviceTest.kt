package org.vndba.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.vndba.core.info.AppInfo
import org.vndba.core.uitesting.MinSdkTest
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import java.io.File

/** The real file of the session, encrypted by the real Android Keystore (`SEC-1`). */
@MinSdkTest
@RunWith(AndroidJUnit4::class)
class SessionStorageDeviceTest {
    @get:Rule
    internal val session = SessionTestRule()

    /** A new cipher, not a new store: a second DataStore on the same file of one process throws. */
    @Test
    fun theSavedFileIsDecryptedByANewInstance() {
        runBlocking { session.repository.saveSession(TEST_TOKEN, Account("u1", "alice", Permissions(listRead = true, listWrite = false))) }

        val fileName = "session.preferences_pb"
        val bytes = File(GlobalContext.get().get<AppInfo>().dataStoreDirectory, fileName).readBytes()
        assertFalse(TEST_TOKEN in bytes.toString(Charsets.ISO_8859_1))

        // The file name is the associated data of the file.
        val decrypted = AndroidKeystoreAead().decrypt(bytes, fileName.encodeToByteArray())
        assertTrue(TEST_TOKEN in decrypted.toString(Charsets.ISO_8859_1))
    }
}
