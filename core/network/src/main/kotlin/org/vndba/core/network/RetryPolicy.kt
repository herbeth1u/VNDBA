package org.vndba.core.network

import kotlin.time.Duration

/**
 * How [HttpCaller] retries a `429`: at most [maxRetries] retries, waiting `backoff[n]` before retry `n + 1` when the
 * response has no usable `Retry-After`, and giving up at once when `Retry-After` is above [maxRetryAfter].
 */
class RetryPolicy(
    val maxRetries: Int,
    val backoff: List<Duration>,
    val maxRetryAfter: Duration,
) {
    init {
        require(maxRetries >= 0) { "maxRetries must be at least 0, was $maxRetries" }
        require(backoff.size >= maxRetries) { "backoff has ${backoff.size} values for $maxRetries retries" }
        require(backoff.all { it > Duration.ZERO }) { "every backoff value must be above zero" }
        require(maxRetryAfter >= Duration.ZERO) { "maxRetryAfter must be at least zero" }
    }
}
