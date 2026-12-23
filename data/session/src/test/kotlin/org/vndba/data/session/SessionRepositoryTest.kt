package org.vndba.data.session

import androidx.datastore.core.CorruptionException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkException
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.AuthInfo
import org.vndba.data.session.model.Permissions
import org.vndba.data.session.model.Session
import org.vndba.data.session.remote.SessionRemoteDataSource
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SessionRepositoryTest {
    private val directory = newTemporaryDirectory()
    private val aead = SoftwareAead()
    private val reporter = RecordingErrorReporter()
    private val api = testApi { jsonResponse(fixture("edge-authinfo.json")) }

    private val aliceInfo = AuthInfo("u1", "alice", listOf("listread", "listwrite"))
    private val alice = Account("u1", "alice", Permissions(listRead = true, listWrite = true))

    @After
    fun cleanUp() {
        directory.deleteRecursively()
    }

    /** One life of the app: a repository on the same file, whose store is closed at the end. */
    private suspend fun <T> TestScope.withRepository(
        api: TestApi = this@SessionRepositoryTest.api,
        aead: SoftwareAead = this@SessionRepositoryTest.aead,
        block: suspend (SessionRepository) -> T,
    ): T {
        val scope = newStoreScope()
        return try {
            block(newRepository(api, directory, scope, aead, reporter))
        } finally {
            scope.closeStore()
        }
    }

    /** A 401 on a call that carries the stored token. */
    private suspend fun SessionRepository.expire() {
        val failure = runCatching { withToken { throw NetworkException.Unauthorized("GET /test") } }.exceptionOrNull()
        assertTrue("got $failure", failure is NetworkException.Unauthorized)
    }

    @Test
    fun mapsAuthInfoToTheModel() =
        runTest {
            val info = withRepository { it.fetchAuthInfo("test-token-value") }

            assertEquals(AuthInfo("u0", "fixture-user", listOf("listread", "listwrite")), info)
        }

    @Test
    fun anErrorOfTheDataSourceIsRethrownUnchanged() =
        runTest {
            val test = testApi { jsonResponse("{}", HttpStatusCode.InternalServerError) }

            val failure =
                withRepository(api = test) { repository ->
                    runCatching { repository.fetchAuthInfo("test-token-value") }.exceptionOrNull()
                }

            assertTrue("expected Server, got $failure", failure is NetworkException.Server)
            assertEquals(500, (failure as NetworkException.Server).status)
            assertEquals("GET /authinfo", failure.endpoint)
        }

    @Test
    fun readsWithoutAWriteDecryptTheFileOnce() =
        runTest {
            withRepository { assertEquals(Session.NotConnected, it.session.first()) }
            assertEquals("no file: nothing to decrypt", 0, aead.decryptions)
            assertEquals("no file: nothing to encrypt", 0, aead.encryptions)

            withRepository { it.saveSession(TEST_TOKEN, aliceInfo) }
            val decryptions = aead.decryptions
            val encryptions = aead.encryptions

            withRepository { repository ->
                repeat(5) { assertEquals(Session.Connected(alice), repository.session.first()) }
                repository.withToken { }
            }
            assertEquals("one decryption for six reads", 1, aead.decryptions - decryptions)
            assertEquals("a read encrypts nothing", encryptions, aead.encryptions)
        }

    @Test
    fun theSessionFollowsTheStoredRecord() =
        runTest {
            withRepository { repository ->
                val emitted = mutableListOf<Session>()
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.session.toList(emitted) }
                assertEquals(listOf<Session>(Session.NotConnected), emitted)

                repository.saveSession(TEST_TOKEN, aliceInfo)
                // Another token of the same account changes the file and not the session: nothing is emitted.
                repository.saveSession("other-token", aliceInfo)
                assertEquals(listOf(Session.NotConnected, Session.Connected(alice)), emitted)

                repository.expire()
                assertEquals(
                    listOf(Session.NotConnected, Session.Connected(alice), Session.Expired(alice)),
                    emitted,
                )
            }
            assertTrue("nothing is reported", reporter.captured.isEmpty())
        }

    @Test
    fun onlyTheKnownPermissionsAreStored() =
        runTest {
            val scope = newStoreScope()
            val source = newDataSource(directory, scope, aead)
            val repository =
                SessionRepository(
                    SessionRemoteDataSource(api.api),
                    source,
                    TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)),
                )

            repository.saveSession(TEST_TOKEN, AuthInfo("u1", "alice", listOf("listread", "admin")))
            assertEquals(setOf("listread"), source.stored.first()?.permissions)
            assertEquals(
                Session.Connected(alice.copy(permissions = Permissions(listRead = true, listWrite = false))),
                repository.session.first(),
            )

            repository.saveSession(TEST_TOKEN, AuthInfo("u1", "alice", emptyList()))
            assertEquals(
                Session.Connected(alice.copy(permissions = Permissions(listRead = false, listWrite = false))),
                repository.session.first(),
            )
            scope.closeStore()
        }

    @Test
    fun withTokenRefusesWithoutAUsableSession() =
        runTest {
            var calls = 0
            withRepository { repository ->
                val notConnected = runCatching { repository.withToken { calls++ } }.exceptionOrNull()
                assertTrue("got $notConnected", notConnected is SessionException.NotConnected)

                repository.saveSession(TEST_TOKEN, aliceInfo)
                repository.expire()

                val expired = runCatching { repository.withToken { calls++ } }.exceptionOrNull()
                assertTrue("got $expired", expired is SessionException.Expired)
                assertFalse("the text holds the token", expired.toString().contains(TEST_TOKEN))
            }
            assertEquals("the block is not called", 0, calls)
            assertTrue("no request is made", api.requests.isEmpty())
        }

    @Test
    fun withTokenHandsTheStoredTokenToTheBlock() =
        runTest {
            withRepository { repository ->
                repository.saveSession(TEST_TOKEN, aliceInfo)
                var received: String? = null

                val result =
                    repository.withToken {
                        received = it
                        42
                    }

                assertEquals(TEST_TOKEN, received)
                assertEquals(42, result)
            }
        }

    @Test
    fun anUnauthorizedBlockExpiresTheSession() =
        runTest {
            withRepository { repository ->
                repository.saveSession(TEST_TOKEN, aliceInfo)

                listOf(
                    NetworkException.Server("GET /test", 500),
                    IllegalStateException("test"),
                    CancellationException("test"),
                ).forEach { other ->
                    val thrown = runCatching { repository.withToken { throw other } }.exceptionOrNull()
                    assertEquals(other::class, thrown?.let { it::class })
                    assertEquals("after $other", Session.Connected(alice), repository.session.first())
                }

                val unauthorized = NetworkException.Unauthorized("GET /test")
                val thrown = runCatching { repository.withToken { throw unauthorized } }.exceptionOrNull()
                assertSame(unauthorized, thrown)
                assertEquals(Session.Expired(alice), repository.session.first())
            }
        }

    @Test
    fun aStale401DoesNotExpireANewerSession() =
        runTest {
            withRepository { repository ->
                repository.saveSession(TEST_TOKEN, aliceInfo)

                val thrown =
                    runCatching {
                        repository.withToken {
                            repository.saveSession("other-token", aliceInfo)
                            throw NetworkException.Unauthorized("GET /test")
                        }
                    }.exceptionOrNull()

                assertTrue("got $thrown", thrown is NetworkException.Unauthorized)
                assertEquals(Session.Connected(alice), repository.session.first())
            }
        }

    @Test
    fun refreshAccountUpdatesTheStoredAccount() =
        runTest(UnconfinedTestDispatcher()) {
            val test = testApi { jsonResponse(REFRESHED_AUTH_INFO) }
            val refreshed = Account("u1", "alicia", Permissions(listRead = false, listWrite = true))
            withRepository(api = test) { repository ->
                repository.saveSession(TEST_TOKEN, aliceInfo)
                val emitted = mutableListOf<Session>()
                backgroundScope.launch { repository.session.toList(emitted) }

                assertEquals(refreshed, repository.refreshAccount(TEST_TOKEN))

                testScheduler.runCurrent()
                assertEquals(listOf<Session>(Session.Connected(alice), Session.Connected(refreshed)), emitted)
                assertEquals("the token is unchanged", TEST_TOKEN, repository.withToken { it })
                assertEquals("the list owner is unchanged", "u1", repository.listOwnerId())

                val encryptions = aead.encryptions
                assertEquals(refreshed, repository.refreshAccount(TEST_TOKEN))

                testScheduler.runCurrent()
                assertEquals("the same answer emits nothing", 2, emitted.size)
                assertEquals("the same answer writes nothing", encryptions, aead.encryptions)
            }
        }

    @Test
    fun refreshAccountOfAReplacedTokenWritesNothing() =
        runTest(UnconfinedTestDispatcher()) {
            var beforeAnswer: suspend () -> Unit = {}
            var status = HttpStatusCode.OK
            val test =
                testApi {
                    beforeAnswer()
                    jsonResponse(REFRESHED_AUTH_INFO, status)
                }
            withRepository(api = test) { repository ->
                repository.saveSession(TEST_TOKEN, aliceInfo)
                beforeAnswer = { repository.saveSession("other-token", aliceInfo) }

                repository.refreshAccount(TEST_TOKEN)

                assertEquals("the new session is kept", Session.Connected(alice), repository.session.first())
                assertEquals("other-token", repository.withToken { it })

                status = HttpStatusCode.Unauthorized
                beforeAnswer = {}
                val unauthorized = runCatching { repository.refreshAccount("other-token") }.exceptionOrNull()
                assertTrue("got $unauthorized", unauthorized is NetworkException.Unauthorized)
                assertEquals("after a 401", Session.Connected(alice), repository.session.first())

                beforeAnswer = { throw IOException("test") }
                val offline = runCatching { repository.refreshAccount("other-token") }.exceptionOrNull()
                assertTrue("got $offline", offline is NetworkException.Offline)
                assertEquals("without a connection", Session.Connected(alice), repository.session.first())

                status = HttpStatusCode.OK
                beforeAnswer = {}
                repository.expire()
                repository.refreshAccount("other-token")
                val session = repository.session.first()
                assertTrue("an expired session stays expired, got $session", session is Session.Expired)
            }
        }

    @Test
    fun theGuardStopsTheRunningOperations() =
        runTest(UnconfinedTestDispatcher()) {
            withRepository { repository ->
                repository.saveSession(TEST_TOKEN, aliceInfo)
                val events = mutableListOf<String>()
                val cleanUp = CompletableDeferred<Unit>()
                val callers =
                    List(2) { number ->
                        async {
                            runCatching {
                                repository.withToken {
                                    events += "start $number"
                                    try {
                                        awaitCancellation()
                                    } finally {
                                        withContext(NonCancellable) { cleanUp.await() }
                                        events += "end $number"
                                    }
                                }
                            }.exceptionOrNull()
                        }
                    }
                val started = events.toList()
                events.clear()

                val endOfTheFirst = CompletableDeferred<Unit>()
                val first =
                    launch {
                        repository.withoutOperations {
                            events += "guard 1"
                            endOfTheFirst.await()
                            events += "end of guard 1"
                        }
                    }
                val second = launch { repository.withoutOperations { events += "guard 2" } }
                testScheduler.runCurrent()
                val duringTheCleanUp = events.toList()

                // Before any assertion: the clean-up cannot be cancelled, so a failure would leave the test waiting for it.
                cleanUp.complete(Unit)
                assertEquals("the operations run in parallel", listOf("start 0", "start 1"), started)
                assertEquals("the guard waits for the clean-up", emptyList<String>(), duringTheCleanUp)
                callers.awaitAll().forEach { assertTrue("got $it", it is SessionException.NotConnected) }
                testScheduler.runCurrent()
                assertEquals(setOf("end 0", "end 1"), events.take(2).toSet())
                assertEquals("the second guard waits for the first", listOf("guard 1"), events.drop(2))

                endOfTheFirst.complete(Unit)
                first.join()
                second.join()
                assertEquals(listOf("guard 1", "end of guard 1", "guard 2"), events.drop(2))
            }
        }

    @Test
    fun aCallerThatIsCancelledGetsACancellation() =
        runTest(UnconfinedTestDispatcher()) {
            withRepository { repository ->
                repository.saveSession(TEST_TOKEN, aliceInfo)
                val cleanUp = CompletableDeferred<Unit>()
                var failure: Throwable? = null
                val caller =
                    launch {
                        failure =
                            runCatching {
                                repository.withToken {
                                    try {
                                        awaitCancellation()
                                    } finally {
                                        withContext(NonCancellable) { cleanUp.await() }
                                    }
                                }
                            }.exceptionOrNull()
                    }
                // Cancelled by its own caller and by a guard: the first one wins.
                caller.cancel()
                val guard = launch { repository.withoutOperations { } }
                cleanUp.complete(Unit)
                caller.join()
                guard.join()

                assertTrue("got $failure", failure is CancellationException)
            }
        }

    @Test
    fun anOperationWaitsForTheEndOfTheGuard() =
        runTest(UnconfinedTestDispatcher()) {
            withRepository { repository ->
                /** Asks for an operation during a guard on [change]. Gives the tokens of its calls and both failures. */
                suspend fun operationDuring(change: suspend () -> Unit): Triple<List<String>, Throwable?, Throwable?> {
                    repository.saveSession(TEST_TOKEN, aliceInfo)
                    val tokens = mutableListOf<String>()
                    val gate = CompletableDeferred<Unit>()
                    val guard =
                        async {
                            runCatching {
                                repository.withoutOperations {
                                    gate.await()
                                    change()
                                }
                            }.exceptionOrNull()
                        }
                    val operation = async { runCatching { repository.withToken { tokens += it } }.exceptionOrNull() }
                    testScheduler.runCurrent()
                    assertTrue("no block is called during the guard", tokens.isEmpty())
                    assertTrue("the operation waits", operation.isActive)
                    gate.complete(Unit)
                    return Triple(tokens, operation.await(), guard.await())
                }

                val (afterLogout, refused, logoutFailure) = operationDuring { repository.clearSession() }
                assertEquals(emptyList<String>(), afterLogout)
                assertTrue("got $refused", refused is SessionException.NotConnected)
                assertNull(logoutFailure)

                val (afterLogin, accepted, loginFailure) =
                    operationDuring { repository.saveSession("other-token", AuthInfo("u2", "bob", emptyList())) }
                assertEquals(listOf("other-token"), afterLogin)
                assertNull(accepted)
                assertNull(loginFailure)

                val (afterFailure, resumed, guardFailure) = operationDuring { throw IllegalStateException("test") }
                assertEquals(listOf(TEST_TOKEN), afterFailure)
                assertNull(resumed)
                assertTrue("got $guardFailure", guardFailure is IllegalStateException)
            }
        }

    @Test
    fun aFileOfAnotherKeyIsReplacedAndReportedOnce() =
        runTest {
            withRepository { it.saveSession(TEST_TOKEN, aliceInfo) }

            withRepository(aead = SoftwareAead()) { repository ->
                assertEquals(Session.NotConnected, repository.session.first())
                repeat(2) {
                    val failure = runCatching { repository.withToken { } }.exceptionOrNull()
                    assertTrue("got $failure", failure is SessionException.NotConnected)
                }
                assertNull(repository.listOwnerId())
                val reported = reporter.captured.single()
                assertTrue("got $reported", reported is CorruptionException)
                assertFalse("the report holds the token", reported.stackTraceToString().contains(TEST_TOKEN))

                repository.saveSession(TEST_TOKEN, aliceInfo)
                assertEquals(Session.Connected(alice), repository.session.first())
                assertEquals(1, reporter.captured.size)
            }
        }

    @Test
    fun clearSessionRemovesEveryKey() =
        runTest {
            withRepository { repository ->
                repository.saveSession(TEST_TOKEN, aliceInfo)
                assertEquals("u1", repository.listOwnerId())

                repository.clearSession()

                assertEquals(Session.NotConnected, repository.session.first())
                assertNull(repository.listOwnerId())
            }
        }

    private companion object {
        /** Another username, `listread` lost, and a permission that the app does not know. */
        const val REFRESHED_AUTH_INFO = """{"id":"u1","username":"alicia","permissions":["listwrite","admin"]}"""
    }
}
