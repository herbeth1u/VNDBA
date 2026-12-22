package org.vndba.data.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.common.DefaultAppDispatchers
import org.vndba.core.network.NetworkException
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.AuthInfo
import org.vndba.data.session.model.Permissions
import org.vndba.data.session.model.Session
import org.vndba.data.session.remote.SessionRemoteDataSource

/** Runs against the real API, only by `./gradlew contractTest` (`API-TEST-3`). Needs `VNDB_TOKEN`. */
class SessionContractTest {
    /** The real client over a temporary encrypted file, which is deleted at the end. */
    private suspend fun withLiveRepository(block: suspend (SessionRepository) -> Unit) {
        val directory = newTemporaryDirectory()
        val scope = CoroutineScope(SupervisorJob() + DefaultAppDispatchers.io)
        try {
            val source = newDataSource(directory, scope)
            block(SessionRepository(SessionRemoteDataSource(liveApi()), source, DefaultAppDispatchers))
        } finally {
            scope.closeStore()
            directory.deleteRecursively()
        }
    }

    @Test
    fun authInfoStillDecodes() =
        runBlocking {
            val token = requireToken()

            val info = SessionRemoteDataSource(liveApi()).fetchAuthInfo(token)

            assertTrue("the user id is not empty", info.id.isNotBlank())
            assertTrue("the user name is not empty", info.username.isNotBlank())
        }

    @Test
    fun theRealAccountIsStoredAndTheTokenComesBack() =
        runBlocking {
            val token = requireToken()

            withLiveRepository { repository ->
                val info = repository.fetchAuthInfo(token)
                repository.saveSession(token, info)

                val permissions = Permissions("listread" in info.permissions, "listwrite" in info.permissions)
                assertEquals(Session.Connected(Account(info.id, info.username, permissions)), repository.session.first())
                // Compared here, so that a failure cannot print the token.
                assertTrue("the stored token is the one that was saved", repository.withToken { it == token })
            }
        }

    @Test
    fun anUnknownTokenExpiresTheSession() =
        runBlocking {
            // The token is not used: the test is skipped with the other authenticated ones.
            requireToken()

            withLiveRepository { repository ->
                repository.saveSession(UNKNOWN_TOKEN, AuthInfo("u1", "nobody", listOf("listread")))

                val failure =
                    runCatching { repository.withToken { repository.fetchAuthInfo(it) } }.exceptionOrNull()

                assertTrue("expected Unauthorized, got $failure", failure is NetworkException.Unauthorized)
                val account = Account("u1", "nobody", Permissions(listRead = true, listWrite = false))
                assertEquals(Session.Expired(account), repository.session.first())
            }
        }

    private companion object {
        /** Made up: VNDB never issued it. */
        const val UNKNOWN_TOKEN = "aaaa-bbbbb-ccccc-dddd-eeeee-fffff-gggg"
    }
}
