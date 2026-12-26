package org.vndba.data.telemetry

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.data.telemetry.datastore.TELEMETRY_FILE_NAME
import org.vndba.data.telemetry.datastore.createTelemetryDataStore
import java.io.File
import java.nio.file.Files
import java.util.UUID

class TelemetryIdRepositoryTest {
    private val directory = Files.createTempDirectory("vndba-telemetry").toFile()
    private val file = File(directory, TELEMETRY_FILE_NAME)
    private val reporter = RecordingErrorReporter()

    @After
    fun cleanUp() {
        directory.deleteRecursively()
    }

    private suspend fun <T> TestScope.withRepository(block: suspend (TelemetryIdRepository) -> T): T = telemetryLife(directory, reporter) { block(it.get()) }

    @Test
    fun theIdentifierIsCreatedOnce() =
        runTest {
            val first =
                withRepository { repository ->
                    // Real threads: the calls overlap.
                    withContext(Dispatchers.Default) { List(20) { async { repository.anonymousId() } }.awaitAll() }
                }
            val id = first.distinct().single()
            assertEquals("a random UUID", 4, UUID.fromString(id).version())
            assertEquals("the canonical form", UUID.fromString(id).toString(), id)
            assertEquals("the next life", id, withRepository { it.anonymousId() })

            storeRaw("not a UUID")
            val replaced = withRepository { it.anonymousId() }
            assertNotEquals(id, replaced)
            assertEquals(4, UUID.fromString(replaced).version())
            assertEquals("the replacement is stored", replaced, withRepository { it.anonymousId() })
            assertEquals(emptyList<Throwable>(), reporter.captured)
        }

    @Test
    fun anUnreadableFileGivesARandomIdentifier() =
        runTest {
            assertTrue(file.mkdir())

            val ids = withRepository { repository -> List(2) { repository.anonymousId() } }

            ids.forEach { assertEquals(4, UUID.fromString(it).version()) }
            assertNotEquals("nothing is stored", ids[0], ids[1])
            assertEquals(emptyList<Throwable>(), reporter.captured)
        }

    private suspend fun storeRaw(text: String) {
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            createTelemetryDataStore(directory, scope, onCorruption = { throw it })
                .edit { it[stringPreferencesKey("anonymous_id")] = text }
        } finally {
            scope.coroutineContext.job.cancelAndJoin()
        }
    }
}
