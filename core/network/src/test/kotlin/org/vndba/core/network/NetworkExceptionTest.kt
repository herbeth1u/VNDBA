package org.vndba.core.network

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
}
