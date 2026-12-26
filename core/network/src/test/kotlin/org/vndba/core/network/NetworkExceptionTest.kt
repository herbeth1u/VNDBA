package org.vndba.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.logging.ExpectedFailure
import java.io.IOException

class NetworkExceptionTest {
    private val endpoint = "GET /things"

    @Test
    fun onlyTheFourExpectedTypesAreExpectedFailures() {
        val expected: List<NetworkException> =
            listOf(
                NetworkException.Offline(endpoint, IOException("down")),
                NetworkException.Unauthorized(endpoint),
                NetworkException.RateLimited(endpoint, null),
                NetworkException.Server(endpoint, 500),
            )
        val unexpected: List<NetworkException> =
            listOf(
                NetworkException.Malformed(endpoint, "JsonDecodingException"),
                NetworkException.Unknown(endpoint, 400, "rejected"),
            )

        expected.forEach { assertTrue("${it::class.simpleName} must be an ExpectedFailure", it is ExpectedFailure) }
        unexpected.forEach { assertFalse("${it::class.simpleName} must not be an ExpectedFailure", it is ExpectedFailure) }
    }

    @Test
    fun theMessagesAreComplete() {
        val endpoint = "POST /vn"

        assertEquals("Unexpected status 418 for POST /vn: text", NetworkException.Unknown(endpoint, 418, "text").message)
        assertEquals("Malformed response from POST /vn: Reason: detail", NetworkException.Malformed(endpoint, "Reason", "detail").message)
        assertEquals("Malformed response from POST /vn: Reason", NetworkException.Malformed(endpoint, "Reason").message)
    }
}
