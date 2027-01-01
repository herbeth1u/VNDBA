package org.vndba.data.config.remote

import org.vndba.core.logging.FeatureFlagReader
import org.vndba.core.logging.flag
import org.vndba.data.config.model.ConfigValues

/** The only class that reads the flags of the server. The keys and types are those of `docs/product/preferences.md`. */
internal class ConfigRemoteDataSource(
    private val flags: FeatureFlagReader,
) {
    /** The usable values of the server. Null when it gave no usable answer. */
    suspend fun fetch(): ConfigValues? {
        if (!flags.reload()) return null
        return ConfigValues(
            errorSampleRate = flags.flag<Double>("telemetry_error_sample_rate"),
            maxMessageChars = flags.flag<Int>("telemetry_max_message_chars"),
            maxErrorsPerProcess = flags.flag<Int>("telemetry_max_errors_per_process"),
            minSupportedAppVersion = flags.flag<String>("min_supported_app_version"),
            privacyPolicyUrl = flags.flag<String>("privacy_policy_url"),
            tokenPageUrl = flags.flag<String>("vndb_token_page_url"),
            genres = flags.flag<List<String>>("genres"),
            listFreshSeconds = flags.flag<Int>("vndb_list_fresh_seconds"),
            listFullReadSeconds = flags.flag<Int>("vndb_list_full_read_seconds"),
            detailsFreshSeconds = flags.flag<Int>("vndb_details_fresh_seconds"),
            releasesFreshSeconds = flags.flag<Int>("vndb_releases_fresh_seconds"),
            bucketCapacity = flags.flag<Int>("vndb_bucket_capacity"),
            bucketRefillMs = flags.flag<Int>("vndb_bucket_refill_ms"),
            maxRetries = flags.flag<Int>("vndb_max_retries"),
            backoffSeconds = flags.flag<List<Double>>("vndb_backoff_seconds"),
            maxRetryAfterSeconds = flags.flag<Int>("vndb_max_retry_after_seconds"),
            maxPages = flags.flag<Int>("vndb_max_pages"),
            maxResultsPerPage = flags.flag<Int>("vndb_max_results_per_page"),
            maxFilterPredicates = flags.flag<Int>("vndb_max_filter_predicates"),
            maxIdsInOr = flags.flag<Int>("vndb_max_ids_in_or"),
            connectTimeoutSeconds = flags.flag<Double>("vndb_connect_timeout_seconds"),
            socketTimeoutSeconds = flags.flag<Double>("vndb_socket_timeout_seconds"),
            callTimeoutSeconds = flags.flag<Double>("vndb_call_timeout_seconds"),
            maxErrorBodyChars = flags.flag<Int>("vndb_max_error_body_chars"),
        ).checked()
    }
}
