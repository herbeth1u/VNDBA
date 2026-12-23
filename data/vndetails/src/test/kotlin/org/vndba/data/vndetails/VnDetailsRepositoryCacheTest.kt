package org.vndba.data.vndetails

import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.testing.CountingDispatcher
import org.vndba.core.testing.fixture
import org.vndba.core.testing.jsonResponse
import org.vndba.data.vndetails.database.CorruptDetailsCacheException
import org.vndba.data.vndetails.database.DETAILS_BLOB_FORMAT
import org.vndba.data.vndetails.database.DetailsSection
import org.vndba.data.vndetails.database.VnDetailsBlobCodec
import org.vndba.data.vndetails.model.VnCharacter
import org.vndba.support.vndbmodel.VnId
import java.io.IOException
import java.time.Instant

/**
 * The cache functions of the Repository, over the in-memory database of the module (`L3-I13` to `L3-I18`): a recording
 * `ErrorReporter`, a clock that the test moves, and the `real-*` fixtures of lot L2 served by a `MockEngine`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VnDetailsRepositoryCacheTest {
    private val v4 = VnId(4)
    private val written = Instant.ofEpochSecond(1_700_000_000L)
    private var opened: DetailsHarness? = null

    @After
    fun tearDown() {
        opened?.close()
    }

    /** Page 1 of each paged endpoint is `more: true`, page 2 is the last one (the fixtures of lot L2). */
    private fun fixtureHandler(): MockRequestHandler {
        var characterCalls = 0
        var releaseCalls = 0
        return { request ->
            when (
                request.url.encodedPath
                    .trimEnd('/')
                    .substringAfterLast('/')
            ) {
                "vn" -> jsonResponse(fixture("real-vn-v4-details.json"))
                "character" -> jsonResponse(fixture(if (characterCalls++ == 0) "real-characters-v4.json" else "edge-characters-shapes.json"))
                "release" -> jsonResponse(fixture(if (releaseCalls++ == 0) "real-releases-v4.json" else "edge-releases-shapes.json"))
                else -> error("Unexpected request ${request.url}")
            }
        }
    }

    /** Page 1 of the characters, then [failure] for every later request. */
    private fun firstPageThenFailure(failure: MockRequestHandler): MockRequestHandler {
        var calls = 0
        return { request -> if (calls++ == 0) jsonResponse(fixture("real-characters-v4.json")) else failure(this, request) }
    }

    /** A Repository on the virtual time of the test, so that a retry with a backoff does not wait. */
    private fun TestScope.newHarness(respond: MockRequestHandler? = null): DetailsHarness =
        DetailsHarness(UnconfinedTestDispatcher(testScheduler)).also {
            if (respond != null) it.respond = respond
            opened = it
        }

    private suspend fun DetailsHarness.storeRaw(
        section: DetailsSection,
        body: ByteArray,
        format: Int = DETAILS_BLOB_FORMAT,
        hash: String = VnDetailsBlobCodec.layoutHash(section),
    ) {
        dao.store(
            VnDetailsBlobEntity(v4.number, section.code, format, hash, fetchedAt = written.epochSecond, body = body),
            now = written.toEpochMilli(),
            ceiling = 100,
        )
    }

    private suspend fun DetailsHarness.accessTime(): Long = scalar("SELECT last_accessed_at FROM vn_details_access WHERE vn_id = 4")

    @Test
    fun refreshThenCachedRoundTrips() =
        runTest {
            val harness = newHarness(fixtureHandler())
            val repository = harness.repository

            val details = repository.refreshDetails(v4)!!
            val characters = repository.refreshCharacters(v4)
            val releases = repository.refreshReleases(v4)

            assertEquals(written, details.fetchedAt)
            assertEquals(written, characters.fetchedAt)
            assertEquals(written, releases.fetchedAt)
            assertTrue(characters.value.isNotEmpty())
            assertTrue(releases.value.isNotEmpty())
            assertEquals(details, repository.cachedDetails(v4))
            assertEquals(characters, repository.cachedCharacters(v4))
            assertEquals(releases, repository.cachedReleases(v4))
        }

    @Test
    fun everyPageOfASectionIsStoredInTheOrderReceived() =
        runTest {
            val harness = newHarness(fixtureHandler())

            val characters = harness.repository.refreshCharacters(v4)

            // Page 1 has three characters and page 2 has two (`c1`, `c2`).
            assertEquals(5, characters.value.size)
            assertEquals(listOf("c1", "c2"), characters.value.takeLast(2).map { it.id })
        }

    @Test
    fun aDifferentFormatOrHashIsAMiss() =
        runTest {
            val harness = newHarness(fixtureHandler())
            harness.repository.refreshCharacters(v4)
            val stored = harness.dao.blob(v4.number, DetailsSection.Characters.code)!!

            harness.dao.upsertBlob(VnDetailsBlobEntity(v4.number, stored.section, 0, stored.layoutHash, stored.fetchedAt, stored.body))
            assertNull("format 0", harness.repository.cachedCharacters(v4))
            assertNotNull("the row stays", harness.dao.blob(v4.number, stored.section))

            harness.dao.upsertBlob(VnDetailsBlobEntity(v4.number, stored.section, stored.format, "0000000000000000", stored.fetchedAt, stored.body))
            assertNull("another hash", harness.repository.cachedCharacters(v4))
            assertNotNull("the row stays", harness.dao.blob(v4.number, stored.section))

            assertTrue("a stale row is not a corrupt row", harness.reporter.captured.isEmpty())
        }

    @Test
    fun aHitRefreshesTheAccessTime() =
        runTest {
            val harness = newHarness(fixtureHandler())
            val refreshed = harness.repository.refreshDetails(v4)!!
            assertEquals(CACHE_EPOCH.toEpochMilli(), harness.accessTime())

            harness.clock.instant = CACHE_EPOCH.plusSeconds(1_000)
            val hit = harness.repository.cachedDetails(v4)

            assertEquals(refreshed.fetchedAt, hit!!.fetchedAt)
            assertEquals(CACHE_EPOCH.plusSeconds(1_000).toEpochMilli(), harness.accessTime())
        }

    @Test
    fun aMissWritesNothing() =
        runTest {
            val harness = newHarness()

            assertNull(harness.repository.cachedDetails(v4))
            assertNull(harness.repository.cachedCharacters(v4))
            assertNull(harness.repository.cachedReleases(v4))

            assertEquals(0L, harness.blobCount())
            assertEquals(0L, harness.accessCount())
        }

    @Test
    fun aCorruptRowIsAMissDeletedAndReportedOnce() =
        runTest {
            val harness = newHarness()
            val truncated = VnDetailsBlobCodec.encode("[" + " ".repeat(2_000) + "]").let { it.copyOf(it.size / 2) }
            val corrupt =
                mapOf(
                    "not gzip" to byteArrayOf(1, 2, 3, 4, 5),
                    "truncated gzip" to truncated,
                    "text that is not JSON" to VnDetailsBlobCodec.encode("this is not json"),
                    "an object where an array is expected" to VnDetailsBlobCodec.encode("{}"),
                    "a record that lacks a property" to VnDetailsBlobCodec.encode("""[{"id":"c1"}]"""),
                    "an invalid VN number" to VnDetailsBlobCodec.encode(INVALID_VN_CHARACTERS),
                )

            for ((name, body) in corrupt) {
                harness.reporter.captured.clear()
                harness.storeRaw(DetailsSection.Characters, body)

                assertNull(name, harness.repository.cachedCharacters(v4))
                assertEquals("$name: one report", 1, harness.reporter.captured.size)
                assertTrue(name, harness.reporter.captured.single() is CorruptDetailsCacheException)
                assertNull("$name: the row is deleted", harness.dao.blob(v4.number, DetailsSection.Characters.code))
                assertEquals("$name: the access row goes with the last blob", 0L, harness.accessCount())

                assertNull(name, harness.repository.cachedCharacters(v4))
                assertEquals("$name: no second report", 1, harness.reporter.captured.size)
            }
        }

    @Test
    fun theReportOfACorruptRowHoldsNoByteOfTheBody() =
        runTest {
            val harness = newHarness()
            harness.storeRaw(DetailsSection.Characters, VnDetailsBlobCodec.encode("""[{"secret-marker":1}]"""))

            harness.repository.cachedCharacters(v4)

            val exception = harness.reporter.captured.single()
            assertNull(exception.cause)
            assertTrue(exception.message.orEmpty(), !exception.message.orEmpty().contains("secret-marker"))
        }

    @Test
    fun aFailureMidwayLeavesTheStoredSectionUnchanged() =
        runTest {
            val harness = newHarness { jsonResponse(fixture("edge-characters-shapes.json")) }
            harness.repository.refreshCharacters(v4)
            val stored = harness.repository.cachedCharacters(v4)!!
            val storedAt = harness.dao.blob(v4.number, DetailsSection.Characters.code)!!.fetchedAt
            harness.clock.instant = CACHE_EPOCH.plusSeconds(500)

            val failures =
                mapOf<String, MockRequestHandler>(
                    "a body that cannot be decoded" to { jsonResponse("""{"results":"not an array","more":false}""") },
                    "a transport error" to { throw IOException("connection lost") },
                    "a server error" to { jsonResponse("{}", HttpStatusCode.InternalServerError) },
                )
            for ((name, failure) in failures) {
                harness.respond = firstPageThenFailure(failure)

                assertNotNull("$name must fail", runCatching { harness.repository.refreshCharacters(v4) }.exceptionOrNull())

                assertEquals(name, stored, harness.repository.cachedCharacters(v4))
                assertEquals(name, storedAt, harness.dao.blob(v4.number, DetailsSection.Characters.code)!!.fetchedAt)
            }
            assertTrue("no corrupt row was reported", harness.reporter.captured.none { it is CorruptDetailsCacheException })
        }

    @Test
    fun aCancellationDuringThePageTwoStoresAndReportsNothing() =
        runTest {
            val reachedPageTwo = CompletableDeferred<Unit>()
            val harness =
                newHarness(
                    firstPageThenFailure {
                        reachedPageTwo.complete(Unit)
                        awaitCancellation()
                    },
                )
            var thrown: Throwable? = null

            val job =
                launch {
                    try {
                        harness.repository.refreshCharacters(v4)
                    } catch (cancelled: CancellationException) {
                        thrown = cancelled
                        throw cancelled
                    }
                }
            runCurrent()
            reachedPageTwo.await()
            job.cancel()
            job.join()

            assertTrue("the CancellationException propagates, got $thrown", thrown is CancellationException)
            assertTrue(harness.reporter.captured.isEmpty())
            assertEquals(0L, harness.blobCount())
        }

    @Test
    fun anUnknownVnStoresNothingAndKeepsAnExistingRow() =
        runTest {
            val harness = newHarness(fixtureHandler())
            val stored = harness.repository.refreshDetails(v4)!!

            harness.respond = { jsonResponse("""{"results":[],"more":false}""") }
            assertNull(harness.repository.refreshDetails(v4))
            assertEquals(stored, harness.repository.cachedDetails(v4))

            assertNull(harness.repository.refreshDetails(VnId(999_999_999)))
            assertEquals(1L, harness.blobCount())
            assertNull(harness.repository.cachedDetails(VnId(999_999_999)))
        }

    @Test
    fun anEmptySectionIsAHit() =
        runTest {
            val harness = newHarness { jsonResponse("""{"results":[],"more":false}""") }

            val refreshed = harness.repository.refreshCharacters(v4)
            val hit = harness.repository.cachedCharacters(v4)

            assertEquals(emptyList<VnCharacter>(), refreshed.value)
            assertNotNull("an empty list is a hit, not null", hit)
            assertEquals(emptyList<VnCharacter>(), hit!!.value)
        }

    @Test
    fun clearDetailsCacheEmptiesBothTables() =
        runTest {
            val harness = newHarness(fixtureHandler())
            harness.repository.refreshDetails(v4)
            harness.repository.refreshCharacters(v4)
            assertEquals(2L, harness.blobCount())
            assertEquals(1L, harness.accessCount())

            harness.repository.clearDetailsCache()

            assertEquals(0L, harness.blobCount())
            assertEquals(0L, harness.accessCount())
        }

    @Test
    fun everyFunctionRunsOnTheIoDispatcher() =
        runTest {
            val counting = CountingDispatcher()
            val harness = DetailsHarness(counting, fixtureHandler()).also { opened = it }
            val repository = harness.repository

            suspend fun assertDispatched(
                name: String,
                block: suspend () -> Unit,
            ) {
                val before = counting.count
                block()
                assertTrue("$name did not use the io dispatcher", counting.count > before)
            }

            assertDispatched("refreshDetails") { repository.refreshDetails(v4) }
            assertDispatched("refreshCharacters") { repository.refreshCharacters(v4) }
            assertDispatched("refreshReleases") { repository.refreshReleases(v4) }
            assertDispatched("cachedDetails") { repository.cachedDetails(v4) }
            assertDispatched("cachedCharacters") { repository.cachedCharacters(v4) }
            assertDispatched("cachedReleases") { repository.cachedReleases(v4) }
            assertDispatched("clearDetailsCache") { repository.clearDetailsCache() }
        }

    private companion object {
        /** A character whose VN number is 0: `VnId` rejects it when the row becomes a model. */
        const val INVALID_VN_CHARACTERS =
            """[{"id":"c1","name":"N","original":null,"aliases":[],"description":null,"image":null,"sex":[],"gender":[],""" +
                """"age":null,"birthday":null,"bloodType":null,"height":null,"weight":null,"bust":null,"waist":null,""" +
                """"hips":null,"cup":null,"traits":[],"vns":[{"id":0,"role":null,"spoiler":null,"release":null}]}]"""
    }
}
