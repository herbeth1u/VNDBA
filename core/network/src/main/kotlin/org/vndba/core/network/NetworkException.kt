package org.vndba.core.network

import org.vndba.core.logging.ExpectedFailure
import kotlin.time.Duration

/**
 * The six failures of a call (`API-CLI-13`). [endpoint] is the HTTP method, one space and the path without its query,
 * for example `POST /things`. No message, property or `toString` holds the token or its header (`L2-I1`).
 *
 * `Offline`, `Unauthorized`, `RateLimited` and `Server` are normal outcomes and are [ExpectedFailure]; `Malformed` and
 * `Unknown` are not, so they are the ones that get reported (`ARCH-STATE-20`).
 */
sealed class NetworkException(
    val endpoint: String,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {
    class Offline(
        endpoint: String,
        cause: Throwable,
    ) : NetworkException(endpoint, "No connection for $endpoint", cause),
        ExpectedFailure

    class Unauthorized(
        endpoint: String,
    ) : NetworkException(endpoint, "Unauthorized (401) for $endpoint"),
        ExpectedFailure

    class RateLimited(
        endpoint: String,
        val retryAfter: Duration?,
    ) : NetworkException(endpoint, "Rate limited (429) for $endpoint"),
        ExpectedFailure

    class Server(
        endpoint: String,
        val status: Int,
    ) : NetworkException(endpoint, "Server error ($status) for $endpoint"),
        ExpectedFailure

    /**
     * [reason] is the simple class name of the decoding exception, [detail] its message. The detail can quote the body.
     */
    class Malformed(
        endpoint: String,
        val reason: String,
        val detail: String? = null,
    ) : NetworkException(
            endpoint,
            "Malformed response from $endpoint: $reason" + detail?.let { ": $it" }.orEmpty(),
        )

    class Unknown(
        endpoint: String,
        val status: Int?,
        val body: String?,
        cause: Throwable? = null,
    ) : NetworkException(
            endpoint,
            if (status == null) {
                "Unexpected failure for $endpoint"
            } else {
                "Unexpected status $status for $endpoint: ${body.orEmpty()}"
            },
            cause,
        )
}
