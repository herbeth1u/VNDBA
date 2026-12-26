package org.vndba.data.session.remote

import org.vndba.data.config.model.VndbClientConfig
import org.vndba.support.vndbclient.VndbClientSettings
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** The same thirteen values, with a `Duration` for each time. */
internal fun VndbClientConfig.toSettings(): VndbClientSettings =
    VndbClientSettings(
        bucketCapacity = bucketCapacity,
        bucketRefillInterval = bucketRefillMs.milliseconds,
        maxRetries = maxRetries,
        backoff = backoffSeconds.map { it.seconds },
        maxRetryAfter = maxRetryAfterSeconds.seconds,
        maxPages = maxPages,
        maxResultsPerPage = maxResultsPerPage,
        maxFilterPredicates = maxFilterPredicates,
        maxIdsInOr = maxIdsInOr,
        connectTimeout = connectTimeoutSeconds.seconds,
        socketTimeout = socketTimeoutSeconds.seconds,
        callTimeout = callTimeoutSeconds.seconds,
        maxErrorBodyChars = maxErrorBodyChars,
    )
