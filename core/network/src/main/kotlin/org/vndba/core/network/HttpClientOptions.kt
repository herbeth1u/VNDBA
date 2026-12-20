package org.vndba.core.network

import kotlin.time.Duration

/**
 * Timeouts of the Ktor client. [request] is the timeout of one whole request, and [Duration.ZERO] means none.
 * [connect] and [socket] are above zero.
 */
class HttpTimeouts(
    val connect: Duration,
    val socket: Duration,
    val request: Duration,
) {
    init {
        require(connect > Duration.ZERO) { "connect must be above zero" }
        require(socket > Duration.ZERO) { "socket must be above zero" }
        require(request >= Duration.ZERO) { "request must be at least zero" }
    }
}

enum class HttpContentEncoding { Gzip }

/** No `Body` and no `All`: a body is never logged (`API-CLI-12`). */
enum class HttpLogLevel { Info, Headers }

fun interface HttpLogSink {
    fun log(message: String)
}

/** [sanitizedHeaders] are compared without case; their values are logged as `***`. */
class HttpLogging(
    val level: HttpLogLevel,
    val sanitizedHeaders: Set<String>,
    val sink: HttpLogSink,
)
