package org.vndba.data.config.model

/** The settings of the VNDB client, as plain values. `:data:config` does not know the client. */
data class VndbClientConfig(
    val bucketCapacity: Int,
    val bucketRefillMs: Int,
    val maxRetries: Int,
    /** At least one value per retry. */
    val backoffSeconds: List<Double>,
    val maxRetryAfterSeconds: Int,
    val maxPages: Int,
    val maxResultsPerPage: Int,
    val maxFilterPredicates: Int,
    val maxIdsInOr: Int,
    val connectTimeoutSeconds: Double,
    val socketTimeoutSeconds: Double,
    /** 0 means no limit. */
    val callTimeoutSeconds: Double,
    val maxErrorBodyChars: Int,
)
