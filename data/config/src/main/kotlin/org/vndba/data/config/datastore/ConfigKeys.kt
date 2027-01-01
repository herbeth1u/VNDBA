package org.vndba.data.config.datastore

import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * The 24 keys of the file, each with the name of its flag. A key and its type never change: they are in the files of
 * the users. The two lists are texts with one entry per line.
 */
internal object ConfigKeys {
    val ERROR_SAMPLE_RATE = doublePreferencesKey("telemetry_error_sample_rate")
    val MAX_MESSAGE_CHARS = intPreferencesKey("telemetry_max_message_chars")
    val MAX_ERRORS_PER_PROCESS = intPreferencesKey("telemetry_max_errors_per_process")
    val MIN_SUPPORTED_APP_VERSION = stringPreferencesKey("min_supported_app_version")
    val PRIVACY_POLICY_URL = stringPreferencesKey("privacy_policy_url")
    val TOKEN_PAGE_URL = stringPreferencesKey("vndb_token_page_url")
    val GENRES = stringPreferencesKey("genres")
    val LIST_FRESH_SECONDS = intPreferencesKey("vndb_list_fresh_seconds")
    val LIST_FULL_READ_SECONDS = intPreferencesKey("vndb_list_full_read_seconds")
    val DETAILS_FRESH_SECONDS = intPreferencesKey("vndb_details_fresh_seconds")
    val RELEASES_FRESH_SECONDS = intPreferencesKey("vndb_releases_fresh_seconds")
    val BUCKET_CAPACITY = intPreferencesKey("vndb_bucket_capacity")
    val BUCKET_REFILL_MS = intPreferencesKey("vndb_bucket_refill_ms")
    val MAX_RETRIES = intPreferencesKey("vndb_max_retries")
    val BACKOFF_SECONDS = stringPreferencesKey("vndb_backoff_seconds")
    val MAX_RETRY_AFTER_SECONDS = intPreferencesKey("vndb_max_retry_after_seconds")
    val MAX_PAGES = intPreferencesKey("vndb_max_pages")
    val MAX_RESULTS_PER_PAGE = intPreferencesKey("vndb_max_results_per_page")
    val MAX_FILTER_PREDICATES = intPreferencesKey("vndb_max_filter_predicates")
    val MAX_IDS_IN_OR = intPreferencesKey("vndb_max_ids_in_or")
    val CONNECT_TIMEOUT_SECONDS = doublePreferencesKey("vndb_connect_timeout_seconds")
    val SOCKET_TIMEOUT_SECONDS = doublePreferencesKey("vndb_socket_timeout_seconds")
    val CALL_TIMEOUT_SECONDS = doublePreferencesKey("vndb_call_timeout_seconds")
    val MAX_ERROR_BODY_CHARS = intPreferencesKey("vndb_max_error_body_chars")
}
