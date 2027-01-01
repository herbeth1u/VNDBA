package org.vndba.data.config

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.testing.FakeFeatureFlagReader
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.data.config.datastore.CONFIG_FILE_NAME
import org.vndba.data.config.datastore.createConfigDataStore
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.config.model.VndbClientConfig
import java.io.File
import java.io.IOException
import java.nio.file.Files

private const val GENRES =
    "Action, Adventure, Cars, Comedy, Dementia, Demons, Drama, Ecchi, Fantasy, Game, Harem, Hentai, Historical, Horror, " +
        "Josei, Kids, Magic, Martial Arts, Mecha, Military, Music, Mystery, Parody, Police, Psychological, Romance, " +
        "Samurai, School, Sci-Fi, Seinen, Shoujo, Shoujo Ai, Shounen, Shounen Ai, Slice of Life, Space, Sports, " +
        "Super Power, Supernatural, Thriller, Vampire, Yaoi, Yuri"

class RemoteConfigRepositoryTest {
    private val directory = Files.createTempDirectory("vndba-config").toFile()
    private val file = File(directory, CONFIG_FILE_NAME)
    private val reporter = RecordingErrorReporter()
    private val flags = FakeFeatureFlagReader()

    @After
    fun cleanUp() {
        directory.deleteRecursively()
    }

    private suspend fun <T> TestScope.withRepository(block: suspend (RemoteConfigRepository) -> T): T = configLife(directory, reporter, flags) { block(it.get()) }

    /** One life of the app in which the server gives [answer]. Returns the configuration at its end. */
    private suspend fun TestScope.refreshWith(answer: Map<String, Any>?): RemoteConfig {
        flags.answer = answer
        return withRepository {
            it.refresh()
            it.config.first()
        }
    }

    // The one place that repeats the defaults, in order to check them (PREF-1).
    @Test
    fun theDefaults() =
        runTest {
            val expected =
                RemoteConfig(
                    errorSampleRate = 1.0,
                    maxMessageChars = 300,
                    maxErrorsPerProcess = 20,
                    minSupportedAppVersion = null,
                    privacyPolicyUrl = "https://herbeth1u.github.io/VNDBA/privacy/",
                    tokenPageUrl = "https://vndb.org/u/tokens",
                    genres = GENRES.split(", "),
                    listFreshSeconds = 300,
                    listFullReadSeconds = 86_400,
                    detailsFreshSeconds = 86_400,
                    releasesFreshSeconds = 259_200,
                    vndbClient =
                        VndbClientConfig(
                            bucketCapacity = 10,
                            bucketRefillMs = 1_600,
                            maxRetries = 3,
                            backoffSeconds = listOf(2.0, 4.0, 8.0),
                            maxRetryAfterSeconds = 30,
                            maxPages = 500,
                            maxResultsPerPage = 100,
                            maxFilterPredicates = 1_000,
                            maxIdsInOr = 100,
                            connectTimeoutSeconds = 10.0,
                            socketTimeoutSeconds = 10.0,
                            callTimeoutSeconds = 15.0,
                            maxErrorBodyChars = 200,
                        ),
                )

            assertEquals(43, expected.genres.size)
            assertEquals(expected, withRepository { it.config.first() })
            assertFalse("the read created the file", file.exists())
        }

    @Test
    fun aRefreshStoresEachFlagAlone() =
        runTest {
            val everything = refreshWith(EVERY_FLAG)
            assertEquals(listOf("Zeta", "Alpha", "Slice of Life"), everything.genres)
            assertEquals(listOf(4.5, 1.0), everything.vndbClient.backoffSeconds)
            assertEquals(3_605, everything.detailsFreshSeconds)
            assertEquals(3_606, everything.releasesFreshSeconds)
            assertEquals("the next life", everything, withRepository { it.config.first() })
            assertEquals("a key of the file is the key of its flag", EVERY_FLAG.keys, storedKeys())

            val default = RemoteConfig.Default
            val answer =
                EVERY_FLAG - "telemetry_max_message_chars" - "min_supported_app_version" +
                    mapOf(
                        "telemetry_max_errors_per_process" to 7,
                        "vndb_list_fresh_seconds" to 59,
                        "genres" to emptyList<String>(),
                        "vndb_max_pages" to "not a number",
                        "vndb_max_retries" to 0,
                        "vndb_backoff_seconds" to emptyList<Double>(),
                    )
            val expected =
                everything.copy(
                    maxMessageChars = default.maxMessageChars,
                    maxErrorsPerProcess = 7,
                    minSupportedAppVersion = null,
                    genres = default.genres,
                    listFreshSeconds = default.listFreshSeconds,
                    vndbClient =
                        everything.vndbClient.copy(
                            maxRetries = 0,
                            backoffSeconds = emptyList(),
                            maxPages = default.vndbClient.maxPages,
                        ),
                )
            assertEquals(expected, refreshWith(answer))
            assertEquals("the next life", expected, withRepository { it.config.first() })
            assertEquals(emptyList<Throwable>(), reporter.captured)
        }

    @Test
    fun anUnusableAnswerChangesNothing() =
        runTest {
            val stored = refreshWith(EVERY_FLAG)

            withRepository { repository ->
                for (answer in listOf(null, emptyMap(), mapOf("another_flag" to 1), mapOf("vndb_max_pages" to 0))) {
                    flags.answer = answer
                    repository.refresh()
                    assertEquals("$answer", stored, repository.config.first())
                }

                flags.answer = EVERY_FLAG + ("vndb_max_pages" to 9)
                repository.refresh()
                assertEquals(
                    "it asks again",
                    9,
                    repository.config
                        .first()
                        .vndbClient.maxPages,
                )

                flags.answer = EVERY_FLAG + ("vndb_max_pages" to 10)
                repository.refresh()
                assertEquals(
                    "once per process",
                    9,
                    repository.config
                        .first()
                        .vndbClient.maxPages,
                )
            }
        }

    @Test
    fun theListOfWaitsGoesWithTheRetries() =
        runTest {
            val short = refreshWith(mapOf("vndb_max_retries" to 5, "vndb_backoff_seconds" to listOf(1.0, 1.0, 1.0))).vndbClient
            assertEquals(3, short.maxRetries)
            assertEquals(listOf(2.0, 4.0, 8.0), short.backoffSeconds)

            val alone = refreshWith(mapOf("vndb_max_retries" to 5)).vndbClient
            assertEquals(3, alone.maxRetries)

            val none = refreshWith(mapOf("vndb_max_retries" to 0, "vndb_backoff_seconds" to emptyList<Double>())).vndbClient
            assertEquals(0, none.maxRetries)
            assertEquals(emptyList<Double>(), none.backoffSeconds)
        }

    @Test
    fun anUnreadableFileGivesTheDefaults() =
        runTest {
            assertTrue(file.mkdir())
            flags.answer = EVERY_FLAG
            withRepository { repository ->
                // `toList` returns: the flow completes.
                assertEquals(listOf(RemoteConfig.Default), repository.config.toList())
                val failure = runCatching { repository.refresh() }.exceptionOrNull()
                assertTrue("expected IOException, got $failure", failure is IOException)
                assertEquals(emptyList<Throwable>(), reporter.captured)

                assertTrue(file.delete())
                repository.refresh()
                assertEquals(
                    "it asks again",
                    108,
                    repository.config
                        .first()
                        .vndbClient.maxPages,
                )
            }

            // A field of 127 bytes that is cut.
            file.writeBytes(byteArrayOf(0x0A, 0x7F))
            withRepository { repository ->
                repeat(2) { assertEquals(RemoteConfig.Default, repository.config.first()) }
            }
            assertTrue("${reporter.captured}", reporter.captured.single() is CorruptionException)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun TestScope.storedKeys(): Set<String> {
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + SupervisorJob())
        return try {
            val store: DataStore<Preferences> = createConfigDataStore(directory, scope, onCorruption = { throw it })
            store.data
                .first()
                .asMap()
                .keys
                .map { it.name }
                .toSet()
        } finally {
            scope.coroutineContext.job.cancelAndJoin()
        }
    }
}
