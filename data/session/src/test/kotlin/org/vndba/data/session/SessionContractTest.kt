package org.vndba.data.session

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.data.session.remote.SessionRemoteDataSource

/** Runs against the real API, only by `./gradlew contractTest` (`API-TEST-3`). Needs `VNDB_TOKEN`. */
class SessionContractTest {
    @Test
    fun authInfoStillDecodes() =
        runBlocking {
            val token = requireToken()

            val info = SessionRemoteDataSource(liveApi()).fetchAuthInfo(token)

            assertTrue("the user id is not empty", info.id.isNotBlank())
            assertTrue("the user name is not empty", info.username.isNotBlank())
        }
}
