package org.vndba.data.session

import org.vndba.core.logging.ExpectedFailure

/**
 * What `SessionRepository.withToken` throws when it cannot hand out a token. Both are normal outcomes
 * (`ARCH-STATE-20`).
 */
sealed class SessionException(
    message: String,
) : Exception(message),
    ExpectedFailure {
    class NotConnected : SessionException("No VNDB account is logged in")

    class Expired : SessionException("The saved VNDB token was rejected")
}
