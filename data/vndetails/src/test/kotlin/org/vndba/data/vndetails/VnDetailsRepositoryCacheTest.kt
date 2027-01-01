package org.vndba.data.vndetails

import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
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
import org.vndba.data.vndetails.database.DetailsKind
import org.vndba.data.vndetails.database.LinkedVnRecord
import org.vndba.data.vndetails.database.VnDetailsBlobCodec
import org.vndba.data.vndetails.database.VnDetailsRecord
import org.vndba.data.vndetails.database.nullCharacterVns
import org.vndba.data.vndetails.database.nullDetails
import org.vndba.data.vndetails.database.toRecord
import org.vndba.data.vndetails.model.CharacterVoice
import org.vndba.data.vndetails.model.VnNotFoundException
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId
import java.io.IOException
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

/**
 * The cache functions of the Repository, over the in-memory database of the module (`L3-I13` to `L3-I18`, `L8-I1`,
 * `L9-I11`): a recording `ErrorReporter`, a clock that the test moves, and the fixtures served by a `MockEngine`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VnDetailsRepositoryCacheTest {
    private val v4 = VnId(OWNER)
    private val c4 = CharacterId(OWNER)
    private val r4 = ReleaseId(OWNER)
    private val kind = DetailsKind.Details
    private val written = Instant.ofEpochSecond(1_700_000_000L)
    private var opened: DetailsHarness? = null

    /** Two different answers of one page. */
    private val firstAnswer = fixture("real-vn-v4-details.json")
    private val secondAnswer = fixture("real-vn-v4-details.json").replace("\"CLANNAD\"", "\"Renamed\"")

    @After
    fun tearDown() {
        opened?.close()
    }

    /** A Repository on the virtual time of the test, so that a retry with a backoff does not wait. */
    private fun TestScope.newHarness(respond: MockRequestHandler? = null): DetailsHarness =
        DetailsHarness(UnconfinedTestDispatcher(testScheduler)).also {
            if (respond != null) it.respond = respond
            opened = it
        }

    /** One kind of row: how it is brought up to date and observed, and bodies of its kind that cannot be read. */
    private class Subject(
        val kind: DetailsKind,
        val refresh: suspend VnDetailsRepository.(Long) -> Unit,
        val observe: VnDetailsRepository.() -> Flow<Any?>,
        val anotherShape: String,
        val lacksAProperty: String,
        val withAnInvalidNumber: String,
    )

    private val subjects =
        listOf(
            Subject(
                DetailsKind.Details,
                refresh = { refreshDetails(v4, it) },
                observe = { observeDetails(v4) },
                anotherShape = "[]",
                lacksAProperty = """{"summary":{}}""",
                withAnInvalidNumber =
                    Json.encodeToString(
                        VnDetailsRecord.serializer(),
                        nullDetails().toRecord().let { it.copy(summary = it.summary.copy(id = 0)) },
                    ),
            ),
            Subject(
                DetailsKind.VnsOfCharacter,
                refresh = { refreshVnsOfCharacter(c4, it) },
                observe = { observeVnsOfCharacter(c4) },
                anotherShape = "[]",
                lacksAProperty = """{"visualNovels":[]}""",
                withAnInvalidNumber = """{"visualNovels":[],"voices":[{"vnId":0,"name":null,"original":null,"note":null}]}""",
            ),
            Subject(
                DetailsKind.VnsOfRelease,
                refresh = { refreshVnsOfRelease(r4, it) },
                observe = { observeVnsOfRelease(r4) },
                anotherShape = "{}",
                lacksAProperty = """[{"id":1}]""",
                withAnInvalidNumber =
                    Json.encodeToString(
                        ListSerializer(LinkedVnRecord.serializer()),
                        nullCharacterVns().toRecord().visualNovels.map { it.copy(id = 0) },
                    ),
            ),
        )

    /** Runs [block] once for each kind, each time with its own database. */
    private fun eachKind(block: suspend TestScope.(Subject) -> Unit) {
        for (subject in subjects) {
            runTest { block(subject) }
            opened?.close()
            opened = null
        }
    }

    @Suppress("LongParameterList") // One parameter per column that a test changes, each with a default.
    private fun row(
        ownerId: Int,
        body: ByteArray,
        kind: DetailsKind = DetailsKind.Details,
        code: Int = kind.code,
        format: Int = DETAILS_BLOB_FORMAT,
        hash: String = VnDetailsBlobCodec.layoutHash(kind),
        accessedAt: Long = written.toEpochMilli(),
    ) = VnDetailsBlobEntity(code, ownerId, format, hash, fetchedAt = written.epochSecond, lastAccessedAt = accessedAt, body = body)

    private suspend fun DetailsHarness.stored(kind: DetailsKind = DetailsKind.Details): VnDetailsBlobEntity? = dao.blob(kind.code, OWNER)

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
            val harness = newHarness { jsonResponse(firstAnswer) }
            val repository = harness.repository

            repository.refreshDetails(v4, ALWAYS)

            assertEquals(written.epochSecond, harness.stored()!!.fetchedAt)
            assertEquals(repository.fetchDetails(v4)!!, repository.observeDetails(v4).first())
        }

    @Test
    fun theAgeDecidesTheRequest() =
        eachKind { subject ->
            val harness = newHarness { jsonResponse(firstAnswer) }
            val repository = harness.repository

            suspend fun requestsAtAge(
                age: Long,
                maxAge: Long,
            ): Int {
                harness.clock.instant = CACHE_EPOCH
                subject.refresh(repository, ALWAYS)
                harness.clock.instant = CACHE_EPOCH.plusSeconds(age)
                return harness.requestsOf { subject.refresh(repository, maxAge) }
            }

            assertEquals("no copy", 1, harness.requestsOf { subject.refresh(repository, ONE_DAY) })
            assertEquals("age 0", 0, requestsAtAge(0, ONE_DAY))
            assertEquals("age 86,399", 0, requestsAtAge(86_399, ONE_DAY))
            assertEquals("age 86,400", 1, requestsAtAge(86_400, ONE_DAY))
            assertEquals("age -1", 1, requestsAtAge(-1, ONE_DAY))
            assertEquals("age 3,600 of 3,600", 1, requestsAtAge(3_600, 3_600))
            assertEquals("always", 1, requestsAtAge(0, ALWAYS))
        }

    @Test
    fun theFlowFollowsTheStoredCopy() =
        runTest {
            val harness = newHarness()
            val repository = harness.repository
            val values = Channel<Any?>(Channel.UNLIMITED)
            val queries = Channel<Any?>(Channel.UNLIMITED)
            backgroundScope.launch(Dispatchers.Default) { repository.observeDetails(v4).collect(values::send) }
            backgroundScope.launch(Dispatchers.Default) { harness.dao.observeBlob(kind.code, v4.number).collect(queries::send) }
            assertNull(values.next())
            queries.next()

            harness.respond = { jsonResponse(firstAnswer) }
            repository.refreshDetails(v4, ALWAYS)
            val first = values.next()
            assertNotNull(first)
            queries.next()

            // An access, then a write to another VN: each runs the query again.
            repository.refreshDetails(v4, ONE_DAY)
            repository.refreshDetails(VnId(5), ALWAYS)
            queries.next()

            harness.respond = { jsonResponse(secondAnswer) }
            repository.refreshDetails(v4, ALWAYS)
            val second = values.next()
            assertNotNull(second)
            assertNotEquals("only a new value is emitted", first, second)

            repository.clearDetailsCache()
            assertNull(values.next())
        }

    @Test
    fun anAccessDecodesNothing() =
        eachKind { subject ->
            val harness = newHarness { jsonResponse(firstAnswer) }
            val repository = harness.repository
            subject.refresh(repository, ALWAYS)
            val values = Channel<Any?>(Channel.UNLIMITED)
            val queries = Channel<Any?>(Channel.UNLIMITED)
            backgroundScope.launch(Dispatchers.Default) { subject.observe(repository).collect(values::send) }
            backgroundScope.launch(Dispatchers.Default) { harness.dao.observeBlob(subject.kind.code, OWNER).collect(queries::send) }
            val first = values.next()
            assertNotNull(first)
            queries.next()

            // The same `fetched_at` and the same body, as after `touch`, with a format that a second reading would refuse:
            // the flow would then give null.
            val stored = harness.stored(subject.kind)!!
            harness.dao.upsert(row(OWNER, stored.body, subject.kind, format = 0, accessedAt = stored.lastAccessedAt + 1))
            queries.next()

            harness.respond = { jsonResponse(secondAnswer) }
            subject.refresh(repository, ALWAYS)
            val second = values.next()
            assertNotNull("the row was read again after an access", second)
            assertNotEquals(first, second)
        }

    @Test
    fun aDifferentFormatOrHashIsAMiss() =
        runTest {
            val harness = newHarness { jsonResponse(firstAnswer) }
            val repository = harness.repository
            repository.refreshDetails(v4, ALWAYS)
            val body = harness.stored()!!.body
            val stale =
                mapOf(
                    "format 0" to row(v4.number, body, format = 0),
                    "another hash" to row(v4.number, body, hash = "0000000000000000"),
                )

            for ((name, row) in stale) {
                harness.dao.upsert(row)
                assertNull(name, repository.observeDetails(v4).first())
                assertNotNull("$name: the row stays", harness.stored())

                assertEquals("$name: it is asked again", 1, harness.requestsOf { repository.refreshDetails(v4, ONE_DAY) })
                assertNotNull(name, repository.observeDetails(v4).first())
            }

            assertTrue("a stale row is not a corrupt row", harness.reporter.captured.isEmpty())
        }

    @Test
    fun aHitRefreshesTheAccessTime() =
        runTest {
            val harness = newHarness { jsonResponse(firstAnswer) }
            harness.repository.refreshDetails(v4, ALWAYS)
            assertEquals(CACHE_EPOCH.toEpochMilli(), harness.stored()!!.lastAccessedAt)

            harness.clock.instant = CACHE_EPOCH.plusSeconds(1_000)
            assertEquals(0, harness.requestsOf { harness.repository.refreshDetails(v4, ONE_DAY) })

            assertEquals(written.epochSecond, harness.stored()!!.fetchedAt)
            assertEquals(CACHE_EPOCH.plusSeconds(1_000).toEpochMilli(), harness.stored()!!.lastAccessedAt)
        }

    @Test
    fun anOldCopyIsTouchedOffline() =
        runTest {
            val harness = newHarness { jsonResponse(firstAnswer) }
            harness.repository.refreshDetails(v4, ALWAYS)
            val stored = harness.repository.observeDetails(v4).first()!!

            harness.clock.instant = CACHE_EPOCH.plusSeconds(ONE_DAY)
            harness.respond = { throw IOException("offline") }
            val failure = runCatching { harness.repository.refreshDetails(v4, ONE_DAY) }.exceptionOrNull()

            assertTrue("expected Offline, got $failure", failure is NetworkException.Offline)
            assertEquals(CACHE_EPOCH.plusSeconds(ONE_DAY).toEpochMilli(), harness.stored()!!.lastAccessedAt)
            assertEquals(stored, harness.repository.observeDetails(v4).first())
        }

    @Test
    fun aMissWritesNothing() =
        runTest {
            val harness = newHarness()

            assertNull(harness.repository.observeDetails(v4).first())

            assertEquals(0L, harness.rowCount())
        }

    @Test
    fun theOldestRowsLeave() {
        for (count in listOf(99, 100, 101)) {
            eachKind { subject ->
                val code = subject.kind.code
                val harness = newHarness { jsonResponse(firstAnswer) }
                // The owners 101, 102, ... with a later access each time, then the owner 101 is read again.
                for (index in 1 until count) {
                    harness.dao.upsert(row(100 + index, byteArrayOf(1), subject.kind, accessedAt = index.toLong()))
                }
                harness.dao.touch(code, 101, now = 1_000L)
                harness.dao.upsert(row(102, byteArrayOf(1), code = OTHER_KIND, accessedAt = 0L))

                subject.refresh(harness.repository, ALWAYS)

                assertEquals("$count rows", minOf(count, 100).toLong(), harness.rowCount(code))
                assertEquals("$count rows: the oldest one", count <= 100, harness.dao.blob(code, 102) != null)
                assertNotNull("$count rows: the one that was read again", harness.dao.blob(code, 101))
                assertNotNull("$count rows: the new one", harness.stored(subject.kind))
                assertEquals("$count rows: the other kind", 1L, harness.rowCount(OTHER_KIND))
            }
        }
    }

    @Test
    fun aCorruptRowIsAMissReportedOnce() =
        eachKind { subject ->
            val harness = newHarness()
            val repository = harness.repository
            val truncated = VnDetailsBlobCodec.encode("[" + " ".repeat(2_000) + "]").let { it.copyOf(it.size / 2) }
            val corrupt =
                mapOf(
                    "not gzip" to byteArrayOf(1, 2, 3, 4, 5),
                    "truncated gzip" to truncated,
                    "text that is not JSON" to VnDetailsBlobCodec.encode("this is not json"),
                    "a root of another shape" to VnDetailsBlobCodec.encode(subject.anotherShape),
                    "a record that lacks a property" to VnDetailsBlobCodec.encode(subject.lacksAProperty),
                    "an invalid number" to VnDetailsBlobCodec.encode(subject.withAnInvalidNumber),
                )

            for ((name, body) in corrupt) {
                harness.reporter.captured.clear()
                harness.dao.upsert(row(OWNER, body, subject.kind))

                assertNull(name, subject.observe(repository).first())
                assertTrue("$name: the flow reports nothing", harness.reporter.captured.isEmpty())

                // VNDB is asked and the request fails, so that the deletion is seen.
                harness.respond = { throw IOException("offline") }
                val failure = runCatching { subject.refresh(repository, ONE_DAY) }.exceptionOrNull()
                assertTrue("$name: expected Offline, got $failure", failure is NetworkException.Offline)
                assertEquals("$name: one report", 1, harness.reporter.captured.size)
                assertTrue(name, harness.reporter.captured.single() is CorruptDetailsCacheException)
                assertNull("$name: the row is deleted", harness.stored(subject.kind))

                harness.respond = { jsonResponse(firstAnswer) }
                subject.refresh(repository, ONE_DAY)
                assertNotNull(name, subject.observe(repository).first())
                assertEquals("$name: no second report", 1, harness.reporter.captured.size)
            }
        }

    @Test
    fun theReportOfACorruptRowHoldsNoByteOfTheBody() =
        runTest {
            val harness = newHarness { jsonResponse(firstAnswer) }
            harness.dao.upsert(row(v4.number, VnDetailsBlobCodec.encode("""{"secret-marker":1}""")))

            harness.repository.refreshDetails(v4, ONE_DAY)

            val exception = harness.reporter.captured.single()
            assertNull(exception.cause)
            assertTrue(exception.message.orEmpty(), !exception.message.orEmpty().contains("secret-marker"))
        }

    @Test
    fun aFailureLeavesTheStoredCopyUnchanged() =
        runTest {
            val harness = newHarness { jsonResponse(firstAnswer) }
            val repository = harness.repository
            repository.refreshDetails(v4, ALWAYS)
            val stored = repository.observeDetails(v4).first()!!
            harness.clock.instant = CACHE_EPOCH.plusSeconds(500)

            val failures =
                mapOf<String, MockRequestHandler>(
                    "a body that cannot be decoded" to { jsonResponse("""{"results":"not an array","more":false}""") },
                    "a transport error" to { throw IOException("connection lost") },
                    "a server error" to { jsonResponse("{}", HttpStatusCode.InternalServerError) },
                )
            for ((name, failure) in failures) {
                harness.respond = failure

                assertNotNull("$name must fail", runCatching { repository.refreshDetails(v4, ALWAYS) }.exceptionOrNull())

                assertEquals(name, stored, repository.observeDetails(v4).first())
                assertEquals(name, written.epochSecond, harness.stored()!!.fetchedAt)
            }
            assertTrue("no corrupt row was reported", harness.reporter.captured.none { it is CorruptDetailsCacheException })
        }

    @Test
    fun anUnknownVnThrowsAndKeepsAnExistingRow() =
        runTest {
            val harness = newHarness { jsonResponse(firstAnswer) }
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
            assertEquals(1L, harness.rowCount())
        }

    @Test
    fun theVoicesOfTheCharacterOnly() =
        runTest {
            fun voice(
                character: String,
                name: String,
            ) = """{"note":"n-$name","character":$character,"staff":{"id":"s1","name":"$name","original":"o-$name"}}"""
            val ofC4 = """{"id":"c4"}"""
            val pages =
                listOf(
                    """{"results":[{"id":"v1","title":"One","va":[${voice(ofC4, "A")},${voice("""{"id":"c5"}""", "B")},${voice(ofC4, "C")}]}],"more":true}""",
                    """{"results":[{"id":"v2","title":"Two","va":[${voice("null", "D")}]},{"id":"v3","title":"Three","va":[{"character":$ofC4}]}],"more":false}""",
                )
            var calls = 0
            val harness = newHarness { jsonResponse(pages[calls++]) }

            harness.repository.refreshVnsOfCharacter(c4, ALWAYS)

            val stored = harness.repository.observeVnsOfCharacter(c4).first()!!
            assertEquals(listOf(VnId(1), VnId(2), VnId(3)), stored.visualNovels.map { it.id })
            assertEquals(
                listOf(
                    CharacterVoice(VnId(1), "A", "o-A", "n-A"),
                    CharacterVoice(VnId(1), "C", "o-C", "n-C"),
                    CharacterVoice(VnId(3), null, null, null),
                ),
                stored.voices,
            )
        }

    @Test
    fun clearingTheCacheErasesEveryRow() =
        runTest {
            val harness = newHarness { jsonResponse(firstAnswer) }
            for (subject in subjects) subject.refresh(harness.repository, ALWAYS)
            harness.dao.upsert(row(1, byteArrayOf(1), code = OTHER_KIND))
            assertEquals(subjects.size + 1L, harness.rowCount())

            harness.repository.clearDetailsCache()

            assertEquals(0L, harness.rowCount())
        }

    @Test
    fun everyFunctionRunsOnTheIoDispatcher() =
        runTest {
            val counting = CountingDispatcher()
            val harness = DetailsHarness(counting, { jsonResponse(firstAnswer) }).also { opened = it }
            val repository = harness.repository

            suspend fun assertDispatched(
                name: String,
                block: suspend () -> Unit,
            ) {
                val before = counting.count
                block()
                assertTrue("$name did not use the io dispatcher", counting.count > before)
            }

            assertDispatched("refreshDetails") { repository.refreshDetails(v4, ALWAYS) }
            assertDispatched("observeDetails") { repository.observeDetails(v4).first() }
            assertDispatched("refreshVnsOfCharacter") { repository.refreshVnsOfCharacter(c4, ALWAYS) }
            assertDispatched("observeVnsOfCharacter") { repository.observeVnsOfCharacter(c4).first() }
            assertDispatched("refreshVnsOfRelease") { repository.refreshVnsOfRelease(r4, ALWAYS) }
            assertDispatched("observeVnsOfRelease") { repository.observeVnsOfRelease(r4).first() }
            assertDispatched("clearDetailsCache") { repository.clearDetailsCache() }
        }

    private companion object {
        /** The maximal age that always asks VNDB, and the default one, in seconds. */
        const val ALWAYS = 0L
        const val ONE_DAY = 86_400L

        /** The number of the owner of every row under test. */
        const val OWNER = 4

        /** A kind that the module does not have. */
        const val OTHER_KIND = 9

        const val NO_RESULT = """{"results":[],"more":false}"""
    }
}
