package org.vndba.data.session

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkException
import org.vndba.data.session.model.AuthInfo
import org.vndba.data.session.remote.SessionRemoteDataSource

class SessionRepositoryTest {
    private fun repository(test: TestApi) = SessionRepository(SessionRemoteDataSource(test.api))

    @Test
    fun mapsAuthInfoToTheModel() =
        runTest {
            val test = testApi { jsonResponse(fixture("edge-authinfo.json")) }

            val info = repository(test).fetchAuthInfo("test-token-value")

            assertEquals(AuthInfo("u0", "fixture-user", listOf("listread", "listwrite")), info)
        }

    @Test
    fun anErrorOfTheDataSourceIsRethrownUnchanged() =
        runTest {
            val test = testApi { jsonResponse("{}", HttpStatusCode.InternalServerError) }

            val failure = runCatching { repository(test).fetchAuthInfo("test-token-value") }.exceptionOrNull()

            assertTrue("expected Server, got $failure", failure is NetworkException.Server)
            assertEquals(500, (failure as NetworkException.Server).status)
            assertEquals("GET /authinfo", failure.endpoint)
        }
}
