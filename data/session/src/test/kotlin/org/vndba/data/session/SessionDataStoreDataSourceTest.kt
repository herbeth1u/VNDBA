package org.vndba.data.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.data.session.datastore.SESSION_FILE_NAME
import org.vndba.data.session.datastore.SessionDataStoreDataSource
import org.vndba.data.session.datastore.SessionPreferenceKeys
import org.vndba.data.session.datastore.StoredSession
import java.io.File
import java.security.GeneralSecurityException

class SessionDataStoreDataSourceTest {
    private val directory = newTemporaryDirectory()
    private val file = File(directory, SESSION_FILE_NAME)
    private val aead = SoftwareAead()
    private val reporter = RecordingErrorReporter()
    private val corruptions = reporter.captured

    private val permissions = setOf("listread", "listwrite")
    private val alice = StoredSession(TEST_TOKEN, "u1", "alice", permissions, expired = false)

    @After
    fun cleanUp() {
        directory.deleteRecursively()
    }

    /** One life of the app: a store on the same file, closed at the end. */
    private suspend fun <T> TestScope.withDataSource(block: suspend (SessionDataStoreDataSource) -> T): T = sessionLife(directory, aead, reporter) { block(it.get()) }

    /** The raw store on the same file, in a life of its own: DataStore allows one store on a file at a time. */
    private suspend fun <T> TestScope.withRawStore(block: suspend (DataStore<Preferences>) -> T): T {
        val scope = newStoreScope()
        return try {
            block(newSessionStore(directory, scope, aead))
        } finally {
            scope.closeStore()
        }
    }

    private suspend fun SessionDataStoreDataSource.saveAlice() = save(TEST_TOKEN, "u1", "alice", permissions)

    @Test
    fun theFileNeverHoldsTheTokenInClear() =
        runTest {
            withDataSource { it.saveAlice() }

            val text = file.readText(Charsets.ISO_8859_1)
            assertFalse("the file holds the token", text.contains(TEST_TOKEN))
            assertFalse("the file holds a key name", text.contains("username"))
            assertEquals(TEST_TOKEN, withDataSource { it.stored.first()?.token })
        }

    @Test
    fun saveWritesEverythingTogether() =
        runTest {
            withDataSource { source ->
                source.saveAlice()
                assertEquals(alice, source.stored.first())
                assertEquals("u1", source.listOwnerId())

                source.markExpired(TEST_TOKEN)
                assertEquals(alice.copy(expired = true), source.stored.first())

                source.saveAlice()
                assertEquals(alice, source.stored.first())
            }
        }

    @Test
    fun aFailingEncryptionLeavesTheFileUnchanged() =
        runTest {
            withDataSource { source ->
                source.saveAlice()
                val before = file.readBytes()

                aead.failEncryption = true
                val failure = runCatching { source.save("other-token", "u2", "bob", emptySet()) }.exceptionOrNull()

                assertTrue("expected GeneralSecurityException, got $failure", failure is GeneralSecurityException)
                assertArrayEquals(before, file.readBytes())
                assertEquals(alice, source.stored.first())
                assertEquals("u1", source.listOwnerId())
            }
        }

    @Test
    fun aPartialRecordReadsAsNothingStored() =
        runTest {
            val required =
                listOf<Preferences.Key<String>>(
                    SessionPreferenceKeys.TOKEN,
                    SessionPreferenceKeys.USER_ID,
                    SessionPreferenceKeys.USERNAME,
                )

            required.forEach { missing ->
                withDataSource { source ->
                    source.saveAlice()
                    assertNotNull(source.stored.first())
                }
                withRawStore { store -> store.edit { it.remove(missing) } }
                assertNull("without ${missing.name}", withDataSource { it.stored.first() })
            }
        }

    @Test
    fun aCorruptedFileReadsAsNotConnectedAndIsReportedOnce() =
        runTest {
            file.writeBytes(ByteArray(15) { (it * 17).toByte() })

            withDataSource { source ->
                assertNull(source.stored.first())
                assertNull(source.stored.first())
                assertEquals(1, corruptions.size)

                source.saveAlice()
                assertEquals(alice, source.stored.first())
                assertEquals(1, corruptions.size)
            }
        }

    @Test
    fun anAlteredFileReadsAsNothingStored() =
        runTest {
            val positions = listOf<(ByteArray) -> Int>({ 0 }, { it.size / 2 }, { it.lastIndex })
            positions.forEach { position ->
                withDataSource { it.saveAlice() }
                corruptions.clear()
                val bytes = file.readBytes()
                val index = position(bytes)
                bytes[index] = (bytes[index].toInt() xor 1).toByte()
                file.writeBytes(bytes)

                assertNull("byte $index changed", withDataSource { it.stored.first() })
                assertEquals("byte $index changed", 1, corruptions.size)
            }
        }

    @Test
    fun markExpiredComparesTheToken() =
        runTest {
            withDataSource { source ->
                source.saveAlice()

                source.markExpired("other-token")
                assertEquals(alice, source.stored.first())

                source.markExpired(TEST_TOKEN)
                assertEquals(alice.copy(expired = true), source.stored.first())
                assertEquals("u1", source.listOwnerId())
            }
        }

    @Test
    fun clearRemovesEveryKey() =
        runTest {
            withDataSource { source ->
                source.saveAlice()

                source.clear()

                assertNull(source.stored.first())
                assertNull(source.listOwnerId())
            }
            assertEquals("no key is left", emptyPreferences(), withRawStore { it.data.first() })
        }

    @Test
    fun theTextOfAStoredSessionHidesTheToken() =
        runTest {
            val text =
                withDataSource {
                    it.saveAlice()
                    it.stored.first().toString()
                }

            assertFalse("the text holds the token", text.contains(TEST_TOKEN))
            assertFalse("the text holds the user name", text.contains("alice"))
        }
}
