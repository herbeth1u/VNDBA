package org.vndba.data.character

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
import org.vndba.data.character.database.CHARACTER_BLOB_FORMAT
import org.vndba.data.character.database.CharacterBlobCodec
import org.vndba.data.character.database.CharacterKind
import org.vndba.data.character.database.CharacterVnRecord
import org.vndba.data.character.database.CorruptCharacterCacheException
import org.vndba.data.character.database.VnCharacterRecord
import org.vndba.data.character.database.nullCharacter
import org.vndba.data.character.database.toRecord
import org.vndba.data.character.model.CharacterNotFoundException
import org.vndba.data.character.model.VnCharacter
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.VnId
import java.io.IOException
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

/**
 * The cache functions of the Repository, over the in-memory database of the module (`L3-I13` to `L3-I18`, `L8-I1`,
 * `L9-I11`): a recording `ErrorReporter`, a clock that the test moves, and the fixtures served by a `MockEngine`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CharacterCacheTest {
    private val v4 = VnId(OWNER)
    private val c4 = CharacterId(OWNER)
    private val kind = CharacterKind.CharactersOfVn
    private val written = Instant.ofEpochSecond(1_700_000_000L)
    private var opened: CharacterHarness? = null

    /** Two different answers of one page. */
    private val firstAnswer = fixture("edge-characters-shapes.json")
    private val secondAnswer = NO_RESULT

    /** [firstAnswer] with another name: an answer that differs for both kinds. */
    private val anotherAnswer = firstAnswer.replace("Char One", "Another name")

    @After
    fun tearDown() {
        opened?.close()
    }

    /** Page 1, which says that there is more, then page 2, the last one (the fixtures of lot L2). */
    private fun twoPages(): MockRequestHandler = firstPageThen { jsonResponse(firstAnswer) }

    /** Page 1, then [next] for every later request. */
    private fun firstPageThen(next: MockRequestHandler): MockRequestHandler {
        var calls = 0
        return { request -> if (calls++ == 0) jsonResponse(fixture("real-characters-v4.json")) else next(this, request) }
    }

    /** A Repository on the virtual time of the test, so that a retry with a backoff does not wait. */
    private fun TestScope.newHarness(respond: MockRequestHandler? = null): CharacterHarness =
        CharacterHarness(UnconfinedTestDispatcher(testScheduler)).also {
            if (respond != null) it.respond = respond
            opened = it
        }

    /** One kind of row: how it is brought up to date and observed, and the shape of its body. */
    private class Subject(
        val kind: CharacterKind,
        val refresh: suspend CharacterRepository.(Long) -> Unit,
        val observe: CharacterRepository.() -> Flow<Any?>,
        val anotherShape: String,
        val bodyOf: (record: String) -> String,
    )

    private val subjects =
        listOf(
            Subject(
                CharacterKind.CharactersOfVn,
                refresh = { refreshCharacters(v4, it) },
                observe = { observeCharacters(v4) },
                anotherShape = "{}",
                bodyOf = { "[$it]" },
            ),
            Subject(
                CharacterKind.Character,
                refresh = { refreshCharacter(c4, it) },
                observe = { observeCharacter(c4) },
                anotherShape = "[]",
                bodyOf = { it },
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
        kind: CharacterKind = CharacterKind.CharactersOfVn,
        code: Int = kind.code,
        format: Int = CHARACTER_BLOB_FORMAT,
        hash: String = CharacterBlobCodec.layoutHash(kind),
        accessedAt: Long = written.toEpochMilli(),
    ) = CharacterBlobEntity(code, ownerId, format, hash, fetchedAt = written.epochSecond, lastAccessedAt = accessedAt, body = body)

    private suspend fun CharacterHarness.stored(kind: CharacterKind = CharacterKind.CharactersOfVn): CharacterBlobEntity? = dao.blob(kind.code, OWNER)

    /** The number of requests that [block] sends. */
    private suspend fun CharacterHarness.requestsOf(block: suspend () -> Unit): Int {
        val before = requests.size
        block()
        return requests.size - before
    }

    /** Room runs its queries on its own context, so the wait is on a real dispatcher. */
    private suspend fun <T> Channel<T>.next(): T = withContext(Dispatchers.Default) { withTimeout(10.seconds) { receive() } }

    @Test
    fun refreshThenObserveRoundTrips() =
        runTest {
            val harness = newHarness(twoPages())
            val repository = harness.repository

            repository.refreshCharacters(v4, ALWAYS)

            assertEquals(written.epochSecond, harness.stored()!!.fetchedAt)
            harness.respond = twoPages()
            assertEquals(repository.characterPages(v4).toList().flatMap { it.items }, repository.observeCharacters(v4).first())
        }

    @Test
    fun everyPageIsStoredInTheOrderReceived() =
        runTest {
            val harness = newHarness(twoPages())

            harness.repository.refreshCharacters(v4, ALWAYS)

            // Page 1 has three characters and page 2 has two (`c1`, `c2`).
            val characters = harness.repository.observeCharacters(v4).first()!!
            assertEquals(5, characters.size)
            assertEquals(listOf(CharacterId(1), CharacterId(2)), characters.takeLast(2).map { it.id })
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
            backgroundScope.launch(Dispatchers.Default) { repository.observeCharacters(v4).collect(values::send) }
            backgroundScope.launch(Dispatchers.Default) { harness.dao.observeBlob(kind.code, v4.number).collect(queries::send) }
            assertNull(values.next())
            queries.next()

            harness.respond = { jsonResponse(firstAnswer) }
            repository.refreshCharacters(v4, ALWAYS)
            val first = values.next()
            assertNotNull(first)
            queries.next()

            // An access, then a write to another VN: each runs the query again.
            repository.refreshCharacters(v4, ONE_DAY)
            repository.refreshCharacters(VnId(5), ALWAYS)
            queries.next()

            harness.respond = { jsonResponse(secondAnswer) }
            repository.refreshCharacters(v4, ALWAYS)
            val second = values.next()
            assertNotNull(second)
            assertNotEquals("only a new value is emitted", first, second)

            repository.clearCharacterCache()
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

            harness.respond = { jsonResponse(anotherAnswer) }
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
            repository.refreshCharacters(v4, ALWAYS)
            val body = harness.stored()!!.body
            val stale =
                mapOf(
                    "format 0" to row(v4.number, body, format = 0),
                    "another hash" to row(v4.number, body, hash = "0000000000000000"),
                )

            for ((name, row) in stale) {
                harness.dao.upsert(row)
                assertNull(name, repository.observeCharacters(v4).first())
                assertNotNull("$name: the row stays", harness.stored())

                assertEquals("$name: it is asked again", 1, harness.requestsOf { repository.refreshCharacters(v4, ONE_DAY) })
                assertNotNull(name, repository.observeCharacters(v4).first())
            }

            assertTrue("a stale row is not a corrupt row", harness.reporter.captured.isEmpty())
        }

    @Test
    fun aHitRefreshesTheAccessTime() =
        runTest {
            val harness = newHarness { jsonResponse(firstAnswer) }
            harness.repository.refreshCharacters(v4, ALWAYS)
            assertEquals(CACHE_EPOCH.toEpochMilli(), harness.stored()!!.lastAccessedAt)

            harness.clock.instant = CACHE_EPOCH.plusSeconds(1_000)
            assertEquals(0, harness.requestsOf { harness.repository.refreshCharacters(v4, ONE_DAY) })

            assertEquals(written.epochSecond, harness.stored()!!.fetchedAt)
            assertEquals(CACHE_EPOCH.plusSeconds(1_000).toEpochMilli(), harness.stored()!!.lastAccessedAt)
        }

    @Test
    fun anOldCopyIsTouchedOffline() =
        runTest {
            val harness = newHarness { jsonResponse(firstAnswer) }
            harness.repository.refreshCharacters(v4, ALWAYS)
            val stored = harness.repository.observeCharacters(v4).first()!!

            harness.clock.instant = CACHE_EPOCH.plusSeconds(ONE_DAY)
            harness.respond = { throw IOException("offline") }
            val failure = runCatching { harness.repository.refreshCharacters(v4, ONE_DAY) }.exceptionOrNull()

            assertTrue("expected Offline, got $failure", failure is NetworkException.Offline)
            assertEquals(CACHE_EPOCH.plusSeconds(ONE_DAY).toEpochMilli(), harness.stored()!!.lastAccessedAt)
            assertEquals(stored, harness.repository.observeCharacters(v4).first())
        }

    @Test
    fun aMissWritesNothing() =
        runTest {
            val harness = newHarness()

            assertNull(harness.repository.observeCharacters(v4).first())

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
            val truncated = CharacterBlobCodec.encode("[" + " ".repeat(2_000) + "]").let { it.copyOf(it.size / 2) }
            val corrupt =
                mapOf(
                    "not gzip" to byteArrayOf(1, 2, 3, 4, 5),
                    "truncated gzip" to truncated,
                    "text that is not JSON" to CharacterBlobCodec.encode("this is not json"),
                    "a root of another shape" to CharacterBlobCodec.encode(subject.anotherShape),
                    "a record that lacks a property" to CharacterBlobCodec.encode(subject.bodyOf("""{"id":1}""")),
                    "an invalid number" to CharacterBlobCodec.encode(subject.bodyOf(withAnInvalidNumber())),
                    "an invalid VN number" to CharacterBlobCodec.encode(subject.bodyOf(withAnInvalidVnNumber())),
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
                assertTrue(name, harness.reporter.captured.single() is CorruptCharacterCacheException)
                assertNull("$name: the row is deleted", harness.stored(subject.kind))

                harness.respond = { jsonResponse(firstAnswer) }
                subject.refresh(repository, ONE_DAY)
                assertNotNull(name, subject.observe(repository).first())
                assertEquals("$name: no second report", 1, harness.reporter.captured.size)
            }
        }

    /** An identifier rejects the number 0 when the row becomes a model. */
    private fun withAnInvalidNumber(): String = Json.encodeToString(VnCharacterRecord.serializer(), nullCharacter().toRecord().copy(id = 0))

    private fun withAnInvalidVnNumber(): String =
        Json.encodeToString(
            VnCharacterRecord.serializer(),
            nullCharacter().toRecord().copy(vns = listOf(CharacterVnRecord(0, null, null, null))),
        )

    @Test
    fun theReportOfACorruptRowHoldsNoByteOfTheBody() =
        runTest {
            val harness = newHarness { jsonResponse(firstAnswer) }
            harness.dao.upsert(row(v4.number, CharacterBlobCodec.encode("""[{"secret-marker":1}]""")))

            harness.repository.refreshCharacters(v4, ONE_DAY)

            val exception = harness.reporter.captured.single()
            assertNull(exception.cause)
            assertTrue(exception.message.orEmpty(), !exception.message.orEmpty().contains("secret-marker"))
        }

    @Test
    fun aFailureMidwayLeavesTheStoredCopyUnchanged() =
        runTest {
            val harness = newHarness { jsonResponse(firstAnswer) }
            val repository = harness.repository
            repository.refreshCharacters(v4, ALWAYS)
            val stored = repository.observeCharacters(v4).first()!!
            val storedAt = harness.stored()!!.fetchedAt
            harness.clock.instant = CACHE_EPOCH.plusSeconds(500)

            val failures =
                mapOf<String, MockRequestHandler>(
                    "a body that cannot be decoded" to { jsonResponse("""{"results":"not an array","more":false}""") },
                    "a transport error" to { throw IOException("connection lost") },
                    "a server error" to { jsonResponse("{}", HttpStatusCode.InternalServerError) },
                )
            for ((name, failure) in failures) {
                harness.respond = firstPageThen(failure)

                assertNotNull("$name must fail", runCatching { repository.refreshCharacters(v4, ALWAYS) }.exceptionOrNull())

                assertEquals(name, stored, repository.observeCharacters(v4).first())
                assertEquals(name, storedAt, harness.stored()!!.fetchedAt)
            }
            assertTrue("no corrupt row was reported", harness.reporter.captured.none { it is CorruptCharacterCacheException })
        }

    @Test
    fun aCancellationDuringThePageTwoStoresAndReportsNothing() =
        runTest {
            val reachedPageTwo = CompletableDeferred<Unit>()
            val harness =
                newHarness(
                    firstPageThen {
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
            assertEquals(0L, harness.rowCount())
        }

    @Test
    fun anEmptyListIsAHit() =
        runTest {
            val harness = newHarness { jsonResponse(NO_RESULT) }

            harness.repository.refreshCharacters(v4, ONE_DAY)

            assertEquals(emptyList<VnCharacter>(), harness.repository.observeCharacters(v4).first())
            assertEquals("an empty list is a hit", 0, harness.requestsOf { harness.repository.refreshCharacters(v4, ONE_DAY) })
        }

    @Test
    fun clearingTheCacheErasesEveryRow() =
        runTest {
            val harness = newHarness { jsonResponse(firstAnswer) }
            for (subject in subjects) subject.refresh(harness.repository, ALWAYS)
            harness.dao.upsert(row(1, byteArrayOf(1), code = OTHER_KIND))
            assertEquals(subjects.size + 1L, harness.rowCount())

            harness.repository.clearCharacterCache()

            assertEquals(0L, harness.rowCount())
        }

    @Test
    fun anUnknownIdentifier() =
        runTest {
            val harness = newHarness { jsonResponse(NO_RESULT) }
            val repository = harness.repository

            suspend fun failure() = runCatching { repository.refreshCharacter(c4, ALWAYS) }.exceptionOrNull()

            assertTrue("without a copy", failure() is CharacterNotFoundException)
            assertEquals("no row is written", 0L, harness.rowCount())

            harness.respond = { jsonResponse(firstAnswer) }
            repository.refreshCharacter(c4, ALWAYS)
            val stored = repository.observeCharacter(c4).first()
            assertNotNull(stored)
            harness.respond = { jsonResponse(NO_RESULT) }

            assertTrue("with a copy", failure() is CharacterNotFoundException)
            assertEquals("the copy stays", stored, repository.observeCharacter(c4).first())
            assertTrue("an expected failure is not reported here", harness.reporter.captured.isEmpty())
        }

    @Test
    fun everyFunctionRunsOnTheIoDispatcher() =
        runTest {
            val counting = CountingDispatcher()
            val harness = CharacterHarness(counting, { jsonResponse(firstAnswer) }).also { opened = it }
            val repository = harness.repository

            suspend fun assertDispatched(
                name: String,
                block: suspend () -> Unit,
            ) {
                val before = counting.count
                block()
                assertTrue("$name did not use the io dispatcher", counting.count > before)
            }

            assertDispatched("refreshCharacters") { repository.refreshCharacters(v4, ALWAYS) }
            assertDispatched("observeCharacters") { repository.observeCharacters(v4).first() }
            assertDispatched("refreshCharacter") { repository.refreshCharacter(c4, ALWAYS) }
            assertDispatched("observeCharacter") { repository.observeCharacter(c4).first() }
            assertDispatched("clearCharacterCache") { repository.clearCharacterCache() }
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
