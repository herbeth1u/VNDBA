package org.vndba.data.session

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkException
import org.vndba.data.session.remote.AuthInfoDto
import org.vndba.data.session.remote.SessionRemoteDataSource

class SessionRemoteDataSourceTest {
    @Test
    fun getsAuthInfoWithTheToken() =
        runTest {
            val test = testApi { jsonResponse(fixture("edge-authinfo.json")) }

            val dto = SessionRemoteDataSource(test.api).fetchAuthInfo("test-token-value")

            assertEquals(AuthInfoDto("u0", "fixture-user", listOf("listread", "listwrite")), dto)
            val request = test.requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/kana/authinfo", request.url.encodedPath)
            assertEquals("Token test-token-value", request.headers[HttpHeaders.Authorization])
        }

    @Test
    fun unauthorizedIsPropagated() =
        runTest {
            val test = testApi { jsonResponse("""{"error":"Invalid token"}""", HttpStatusCode.Unauthorized) }

            val failure = runCatching { SessionRemoteDataSource(test.api).fetchAuthInfo("test-token-value") }.exceptionOrNull()

            assertTrue("expected Unauthorized, got $failure", failure is NetworkException.Unauthorized)
            assertEquals("GET /authinfo", (failure as NetworkException).endpoint)
            assertTrue("an expected failure is not reported", test.reporter.captured.isEmpty())
        }

    @Test
    fun aBlankTokenIsRejectedBeforeAnyRequest() =
        runTest {
            val test = testApi { jsonResponse("{}") }

            val failure = runCatching { SessionRemoteDataSource(test.api).fetchAuthInfo(" ") }.exceptionOrNull()

            assertTrue("expected Unauthorized, got $failure", failure is NetworkException.Unauthorized)
            assertNull(test.requests.firstOrNull())
        }

    @Test
    fun aTokenThatAHeaderCannotCarryIsRefusedWithoutARequest() =
        runTest {
            val test = testApi { jsonResponse("{}") }
            val middle = TEST_TOKEN.length / 2

            listOf("\n", "\u0001").forEach { inserted ->
                val token = TEST_TOKEN.take(middle) + inserted + TEST_TOKEN.drop(middle)
                val failure = runCatching { SessionRemoteDataSource(test.api).fetchAuthInfo(token) }.exceptionOrNull()

                assertTrue("expected Unauthorized, got $failure", failure is NetworkException.Unauthorized)
                assertFalse("the text holds the token", failure.toString().contains(token))
            }
            assertTrue("no request is made", test.requests.isEmpty())
            assertTrue("nothing is reported", test.reporter.captured.isEmpty())
        }
}
