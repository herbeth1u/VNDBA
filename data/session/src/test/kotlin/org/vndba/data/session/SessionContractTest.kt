package org.vndba.data.session

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.Koin
import org.vndba.core.common.DefaultAppDispatchers
import org.vndba.core.network.NetworkException
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import org.vndba.data.session.model.Session
import org.vndba.data.session.remote.SessionRemoteDataSource
import org.vndba.support.vndbtesting.liveVndbModule
import org.vndba.support.vndbtesting.requireToken

/** Runs against the real API, only by `./gradlew contractTest` (`API-TEST-3`). Needs `VNDB_TOKEN`. */
class SessionContractTest {
    /** The real client over a temporary encrypted file, which is deleted at the end. */
    private suspend fun withLiveSession(block: suspend (Koin) -> Unit) {
        val directory = newTemporaryDirectory()
        try {
            sessionLife(directory, SoftwareAead(), listOf(liveVndbModule()), DefaultAppDispatchers, block)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun authInfoStillDecodes() =
        runBlocking {
            val token = requireToken()

            withLiveSession { koin ->
                val info = koin.get<SessionRemoteDataSource>().fetchAuthInfo(token)

                assertTrue("the user id is not empty", info.id.isNotBlank())
                assertTrue("the user name is not empty", info.username.isNotBlank())
            }
        }

    @Test
    fun theRealAccountIsStoredAndTheTokenComesBack() =
        runBlocking {
            val token = requireToken()

            withLiveSession { koin ->
                val repository = koin.get<SessionRepository>()
                val account = repository.fetchAccount(token)
                repository.saveSession(token, account)

                assertEquals(Session.Connected(account), repository.session.first())
                // Compared here, so that a failure cannot print the token.
                assertTrue("the stored token is the one that was saved", repository.withToken { it == token })
            }
        }

    @Test
    fun anUnknownTokenExpiresTheSession() =
        runBlocking {
            // The token is not used: the test is skipped with the other authenticated ones.
            requireToken()

            withLiveSession { koin ->
                val repository = koin.get<SessionRepository>()
                val account = Account("u1", "nobody", Permissions(listRead = true, listWrite = false))
                repository.saveSession(UNKNOWN_TOKEN, account)

                val failure =
                    runCatching { repository.withToken { repository.fetchAccount(it) } }.exceptionOrNull()

                assertTrue("expected Unauthorized, got $failure", failure is NetworkException.Unauthorized)
                assertEquals(Session.Expired(account), repository.session.first())
            }
        }

    private companion object {
        /** Made up: VNDB never issued it. */
        const val UNKNOWN_TOKEN = "aaaa-bbbbb-ccccc-dddd-eeeee-fffff-gggg"
    }
}
