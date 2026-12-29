package org.vndba.data.vndetails

import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkException
import org.vndba.core.testing.CountingDispatcher
import org.vndba.core.testing.fixture
import org.vndba.core.testing.jsonResponse
import org.vndba.data.vndetails.database.CorruptDetailsCacheException
import org.vndba.data.vndetails.database.DETAILS_BLOB_FORMAT
import org.vndba.data.vndetails.database.DetailsSection
import org.vndba.data.vndetails.database.VnDetailsBlobCodec
import org.vndba.data.vndetails.model.VnCharacter
import org.vndba.data.vndetails.model.VnNotFoundException
import org.vndba.support.vndbmodel.VnId
import java.io.IOException
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

/**
 * The cache functions of the Repository, over the in-memory database of the module (`L3-I13` to `L3-I18`, `L8-I1`): a
 * recording `ErrorReporter`, a clock that the test moves, and the fixtures of lot L2 served by a `MockEngine`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VnDetailsRepositoryCacheTest {
    private val v4 = VnId(4)
    private val written = Instant.ofEpochSecond(1_700_000_000L)
    private var opened: DetailsHarness? = null

    /** The three sections, each with its two functions and two different answers of one page. */
    private val sectionCases =
        listOf(
            SectionCase(
                section = DetailsSection.Details,
                firstAnswer = fixture("real-vn-v4-details.json"),
                secondAnswer = fixture("real-vn-v4-details.json").replace("\"CLANNAD\"", "\"Renamed\""),
                observe = VnDetailsRepository::observeDetails,
                refresh = VnDetailsRepository::refreshDetails,
            ),
            SectionCase(
                section = DetailsSection.Characters,
                firstAnswer = fixture("edge-characters-shapes.json"),
                secondAnswer = NO_RESULT,
                observe = VnDetailsRepository::observeCharacters,
                refresh = VnDetailsRepository::refreshCharacters,
            ),
            SectionCase(
                section = DetailsSection.Releases,
                firstAnswer = fixture("edge-releases-shapes.json"),
                secondAnswer = NO_RESULT,
                observe = VnDetailsRepository::observeReleases,
                refresh = VnDetailsRepository::refreshReleases,
            ),
        )

    private class SectionCase(
        val section: DetailsSection,
        val firstAnswer: String,
        val secondAnswer: String,
        val observe: (VnDetailsRepository, VnId) -> Flow<Any?>,
        val refresh: suspend (VnDetailsRepository, VnId, Long) -> Unit,
    )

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

    /** The number of requests that [block] sends. */
    private suspend fun DetailsHarness.requestsOf(block: suspend () -> Unit): Int {
        val before = requests.size
        block()
        return requests.size - before
    }

    /** Room runs its queries on its own context, so the wait is on a real dispatcher. */
    private suspend fun <T> Channel<T>.next(): T = withContext(Dispatchers.Default) { withTimeout(10.seconds) { receive() } }

    @Test
    fun refreshThenObserveRoundTrips() =
        runTest {
            val harness = newHarness(fixtureHandler())
            val repository = harness.repository

            repository.refreshDetails(v4, ALWAYS)
            repository.refreshCharacters(v4, ALWAYS)
            repository.refreshReleases(v4, ALWAYS)

            for (section in DetailsSection.entries) {
                assertEquals("$section", written.epochSecond, harness.dao.blob(v4.number, section.code)!!.fetchedAt)
            }
            harness.respond = fixtureHandler()
            assertEquals(repository.fetchDetails(v4)!!, repository.observeDetails(v4).first())
            assertEquals(repository.characterPages(v4).toList().flatMap { it.items }, repository.observeCharacters(v4).first())
            assertEquals(repository.releasePages(v4).toList().flatMap { it.items }, repository.observeReleases(v4).first())
        }

    @Test
    fun theAgeDecidesTheRequest() =
        runTest {
            val harness = newHarness()
            val repository = harness.repository
            for (case in sectionCases) {
                harness.respond = { jsonResponse(case.firstAnswer) }

                suspend fun requestsAtAge(
                    age: Long,
                    maxAge: Long,
                ): Int {
                    harness.clock.instant = CACHE_EPOCH
                    case.refresh(repository, v4, ALWAYS)
                    harness.clock.instant = CACHE_EPOCH.plusSeconds(age)
                    return harness.requestsOf { case.refresh(repository, v4, maxAge) }
                }

                assertEquals("${case.section}: no copy", 1, harness.requestsOf { case.refresh(repository, v4, ONE_DAY) })
                assertEquals("${case.section}: age 0", 0, requestsAtAge(0, ONE_DAY))
                assertEquals("${case.section}: age 86,399", 0, requestsAtAge(86_399, ONE_DAY))
                assertEquals("${case.section}: age 86,400", 1, requestsAtAge(86_400, ONE_DAY))
                assertEquals("${case.section}: age -1", 1, requestsAtAge(-1, ONE_DAY))
                assertEquals("${case.section}: age 3,600 of 3,600", 1, requestsAtAge(3_600, 3_600))
                assertEquals("${case.section}: always", 1, requestsAtAge(0, ALWAYS))
            }
        }

    @Test
    fun theFlowFollowsTheStoredSection() =
        runTest {
            val harness = newHarness()
            val repository = harness.repository
            for (case in sectionCases) {
                val name = "${case.section}"
                val values = Channel<Any?>(Channel.UNLIMITED)
                val queries = Channel<Any?>(Channel.UNLIMITED)
                backgroundScope.launch(Dispatchers.Default) { case.observe(repository, v4).collect(values::send) }
                backgroundScope.launch(Dispatchers.Default) { harness.dao.observeBlob(v4.number, case.section.code).collect(queries::send) }
                assertNull(name, values.next())
                queries.next()

                harness.respond = { jsonResponse(case.firstAnswer) }
                case.refresh(repository, v4, ALWAYS)
                val first = values.next()
                assertNotNull(name, first)
                queries.next()

                // An access, then a write to another VN, which runs the query again.
                case.refresh(repository, v4, ONE_DAY)
                case.refresh(repository, VnId(5), ALWAYS)
                queries.next()

                harness.respond = { jsonResponse(case.secondAnswer) }
                case.refresh(repository, v4, ALWAYS)
                val second = values.next()
                assertNotNull(name, second)
                assertNotEquals("$name: only a new value is emitted", first, second)

                repository.clearDetailsCache()
                assertNull(name, values.next())
            }
        }

    @Test
    fun everyPageOfASectionIsStoredInTheOrderReceived() =
        runTest {
            val harness = newHarness(fixtureHandler())

            harness.repository.refreshCharacters(v4, ALWAYS)

            // Page 1 has three characters and page 2 has two (`c1`, `c2`).
            val characters = harness.repository.observeCharacters(v4).first()!!
            assertEquals(5, characters.size)
            assertEquals(listOf("c1", "c2"), characters.takeLast(2).map { it.id })
        }

    @Test
    fun aDifferentFormatOrHashIsAMiss() =
        runTest {
            val harness = newHarness { jsonResponse(fixture("edge-characters-shapes.json")) }
            val repository = harness.repository
            repository.refreshCharacters(v4, ALWAYS)
            val stored = harness.dao.blob(v4.number, DetailsSection.Characters.code)!!
            val stale =
                mapOf(
                    "format 0" to VnDetailsBlobEntity(v4.number, stored.section, 0, stored.layoutHash, stored.fetchedAt, stored.body),
                    "another hash" to VnDetailsBlobEntity(v4.number, stored.section, stored.format, "0000000000000000", stored.fetchedAt, stored.body),
                )

            for ((name, row) in stale) {
                harness.dao.upsertBlob(row)
                assertNull(name, repository.observeCharacters(v4).first())
                assertNotNull("$name: the row stays", harness.dao.blob(v4.number, stored.section))

                assertEquals("$name: it is asked again", 1, harness.requestsOf { repository.refreshCharacters(v4, ONE_DAY) })
                assertNotNull(name, repository.observeCharacters(v4).first())
            }

            assertTrue("a stale row is not a corrupt row", harness.reporter.captured.isEmpty())
        }

    @Test
    fun aHitRefreshesTheAccessTime() =
        runTest {
            val harness = newHarness(fixtureHandler())
            harness.repository.refreshDetails(v4, ALWAYS)
            assertEquals(CACHE_EPOCH.toEpochMilli(), harness.accessTime())

            harness.clock.instant = CACHE_EPOCH.plusSeconds(1_000)
            assertEquals(0, harness.requestsOf { harness.repository.refreshDetails(v4, ONE_DAY) })

            assertEquals(written.epochSecond, harness.dao.blob(v4.number, DetailsSection.Details.code)!!.fetchedAt)
            assertEquals(CACHE_EPOCH.plusSeconds(1_000).toEpochMilli(), harness.accessTime())
        }

    @Test
    fun anOldCopyIsTouchedOffline() =
        runTest {
            val harness = newHarness(fixtureHandler())
            harness.repository.refreshDetails(v4, ALWAYS)
            val stored = harness.repository.observeDetails(v4).first()!!

            harness.clock.instant = CACHE_EPOCH.plusSeconds(ONE_DAY)
            harness.respond = { throw IOException("offline") }
            val failure = runCatching { harness.repository.refreshDetails(v4, ONE_DAY) }.exceptionOrNull()

            assertTrue("expected Offline, got $failure", failure is NetworkException.Offline)
            assertEquals(CACHE_EPOCH.plusSeconds(ONE_DAY).toEpochMilli(), harness.accessTime())
            assertEquals(stored, harness.repository.observeDetails(v4).first())
        }

    @Test
    fun aMissWritesNothing() =
        runTest {
            val harness = newHarness()

            for (case in sectionCases) assertNull("${case.section}", case.observe(harness.repository, v4).first())

            assertEquals(0L, harness.blobCount())
            assertEquals(0L, harness.accessCount())
        }

    @Test
    fun aCorruptRowIsAMissDeletedAndReportedOnce() =
        runTest {
            val harness = newHarness()
            val repository = harness.repository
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

                assertNull(name, repository.observeCharacters(v4).first())
                assertTrue("$name: the flow reports nothing", harness.reporter.captured.isEmpty())

                // VNDB is asked and the request fails, so that the deletion is seen.
                harness.respond = { throw IOException("offline") }
                val failure = runCatching { repository.refreshCharacters(v4, ONE_DAY) }.exceptionOrNull()
                assertTrue("$name: expected Offline, got $failure", failure is NetworkException.Offline)
                assertEquals("$name: one report", 1, harness.reporter.captured.size)
                assertTrue(name, harness.reporter.captured.single() is CorruptDetailsCacheException)
                assertNull("$name: the row is deleted", harness.dao.blob(v4.number, DetailsSection.Characters.code))
                assertEquals("$name: the access row goes with the last blob", 0L, harness.accessCount())

                harness.respond = { jsonResponse(NO_RESULT) }
                repository.refreshCharacters(v4, ONE_DAY)
                assertEquals(name, emptyList<VnCharacter>(), repository.observeCharacters(v4).first())
                assertEquals("$name: no second report", 1, harness.reporter.captured.size)
            }
        }

    @Test
    fun theReportOfACorruptRowHoldsNoByteOfTheBody() =
        runTest {
            val harness = newHarness { jsonResponse(NO_RESULT) }
            harness.storeRaw(DetailsSection.Characters, VnDetailsBlobCodec.encode("""[{"secret-marker":1}]"""))

            harness.repository.refreshCharacters(v4, ONE_DAY)

            val exception = harness.reporter.captured.single()
            assertNull(exception.cause)
            assertTrue(exception.message.orEmpty(), !exception.message.orEmpty().contains("secret-marker"))
        }

    @Test
    fun aFailureMidwayLeavesTheStoredSectionUnchanged() =
        runTest {
            val harness = newHarness { jsonResponse(fixture("edge-characters-shapes.json")) }
            val repository = harness.repository
            repository.refreshCharacters(v4, ALWAYS)
            val stored = repository.observeCharacters(v4).first()!!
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

                assertNotNull("$name must fail", runCatching { repository.refreshCharacters(v4, ALWAYS) }.exceptionOrNull())

                assertEquals(name, stored, repository.observeCharacters(v4).first())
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
                        harness.repository.refreshCharacters(v4, ALWAYS)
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
    fun anUnknownVnThrowsAndKeepsAnExistingRow() =
        runTest {
            val harness = newHarness(fixtureHandler())
            val repository = harness.repository
            val unknown = VnId(999_999_999)
            repository.refreshDetails(v4, ALWAYS)
            val stored = repository.observeDetails(v4).first()!!

            harness.respond = { jsonResponse(NO_RESULT) }
            for (id in listOf(v4, unknown)) {
                val failure = runCatching { repository.refreshDetails(id, ALWAYS) }.exceptionOrNull()
                assertTrue("$id: expected VnNotFoundException, got $failure", failure is VnNotFoundException)
            }

            assertEquals(stored, repository.observeDetails(v4).first())
            assertNull(repository.observeDetails(unknown).first())
            assertEquals(1L, harness.blobCount())
        }

    @Test
    fun anEmptySectionIsAHit() =
        runTest {
            val harness = newHarness { jsonResponse(NO_RESULT) }

            harness.repository.refreshCharacters(v4, ONE_DAY)

            assertEquals(emptyList<VnCharacter>(), harness.repository.observeCharacters(v4).first())
            assertEquals("an empty list is a hit", 0, harness.requestsOf { harness.repository.refreshCharacters(v4, ONE_DAY) })
        }

    @Test
    fun clearDetailsCacheEmptiesBothTables() =
        runTest {
            val harness = newHarness(fixtureHandler())
            harness.repository.refreshDetails(v4, ALWAYS)
            harness.repository.refreshCharacters(v4, ALWAYS)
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

            for (case in sectionCases) {
                assertDispatched("refresh of ${case.section}") { case.refresh(repository, v4, ALWAYS) }
                assertDispatched("observe of ${case.section}") { case.observe(repository, v4).first() }
            }
            assertDispatched("clearDetailsCache") { repository.clearDetailsCache() }
        }

    private companion object {
        /** The maximal age that always asks VNDB, and the default one, in seconds. */
        const val ALWAYS = 0L
        const val ONE_DAY = 86_400L

        const val NO_RESULT = """{"results":[],"more":false}"""

        /** A character whose VN number is 0: `VnId` rejects it when the row becomes a model. */
        const val INVALID_VN_CHARACTERS =
            """[{"id":"c1","name":"N","original":null,"aliases":[],"description":null,"image":null,"sex":[],"gender":[],""" +
                """"age":null,"birthday":null,"bloodType":null,"height":null,"weight":null,"bust":null,"waist":null,""" +
                """"hips":null,"cup":null,"traits":[],"vns":[{"id":0,"role":null,"spoiler":null,"release":null}]}]"""
    }
}
