package org.vndba.data.session

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.core.network.NetworkException
import org.vndba.core.testing.fixture
import org.vndba.core.testing.jsonResponse
import org.vndba.data.session.remote.AuthInfoDto
import org.vndba.data.session.remote.SessionRemoteDataSource
import org.vndba.support.vndbtesting.FakeVndbServer

class SessionRemoteDataSourceTest : KoinTest {
    private val server = FakeVndbServer()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(sessionDataModule)
            modules(server.module)
        }

    private val remote: SessionRemoteDataSource by inject()

    @Test
    fun getsAuthInfoWithTheToken() =
        runTest {
            server.answer = { jsonResponse(fixture("edge-authinfo.json")) }

            val dto = remote.fetchAuthInfo("test-token-value")

            assertEquals(AuthInfoDto("u0", "fixture-user", listOf("listread", "listwrite")), dto)
            val request = server.requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/kana/authinfo", request.url.encodedPath)
            assertEquals("Token test-token-value", request.headers[HttpHeaders.Authorization])
        }

    @Test
    fun unauthorizedIsPropagated() =
        runTest {
            server.answer = { jsonResponse("""{"error":"Invalid token"}""", HttpStatusCode.Unauthorized) }

            val failure = runCatching { remote.fetchAuthInfo("test-token-value") }.exceptionOrNull()

            assertTrue("expected Unauthorized, got $failure", failure is NetworkException.Unauthorized)
            assertEquals("GET /authinfo", (failure as NetworkException).endpoint)
            assertTrue("an expected failure is not reported", server.reporter.captured.isEmpty())
        }

    @Test
    fun aBlankTokenIsRejectedBeforeAnyRequest() =
        runTest {
            server.answer = { jsonResponse("{}") }

            val failure = runCatching { remote.fetchAuthInfo(" ") }.exceptionOrNull()

            assertTrue("expected Unauthorized, got $failure", failure is NetworkException.Unauthorized)
            assertNull(server.requests.firstOrNull())
        }

    @Test
    fun aTokenThatAHeaderCannotCarryIsRefusedWithoutARequest() =
        runTest {
            server.answer = { jsonResponse("{}") }
            val middle = TEST_TOKEN.length / 2

            listOf("\n", "\u0001").forEach { inserted ->
                val token = TEST_TOKEN.take(middle) + inserted + TEST_TOKEN.drop(middle)
                val failure = runCatching { remote.fetchAuthInfo(token) }.exceptionOrNull()

                assertTrue("expected Unauthorized, got $failure", failure is NetworkException.Unauthorized)
                assertFalse("the text holds the token", failure.toString().contains(token))
            }
            assertTrue("no request is made", server.requests.isEmpty())
            assertTrue("nothing is reported", server.reporter.captured.isEmpty())
        }
}
