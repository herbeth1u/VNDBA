package org.vndba.data.config.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.vndba.data.config.model.ConfigValues
import org.vndba.data.config.model.RemoteConfig
import java.io.IOException

/** The only class that reads or writes the file of the remote configuration (`ARCH-MOD-12`). */
internal class ConfigDataStoreDataSource(
    private val store: DataStore<Preferences>,
) {
    /**
     * Always emits a complete configuration: each value is the stored one, or else its default. When the file cannot be
     * read, the defaults are emitted and the flow ends: the next collection reads the file again. This failure is not
     * reported, because a report reads the sample rate and the message length in this file.
     */
    val config: Flow<RemoteConfig> =
        store.data
            .catch { failure ->
                if (failure !is IOException) throw failure
                emit(emptyPreferences())
            }.map { it.toConfigValues().checked().toRemoteConfig() }
            .distinctUntilChanged()

    /**
     * In one `edit`: writes each value that is not null, and removes the key of each null, so that its default applies.
     * Throws an `IOException` when the file cannot be written.
     */
    suspend fun replace(values: ConfigValues) {
        store.edit { it.putAll(values) }
    }
}

private fun Preferences.toConfigValues(): ConfigValues =
    ConfigValues(
        errorSampleRate = this[ConfigKeys.ERROR_SAMPLE_RATE],
        maxMessageChars = this[ConfigKeys.MAX_MESSAGE_CHARS],
        maxErrorsPerProcess = this[ConfigKeys.MAX_ERRORS_PER_PROCESS],
        minSupportedAppVersion = this[ConfigKeys.MIN_SUPPORTED_APP_VERSION],
        privacyPolicyUrl = this[ConfigKeys.PRIVACY_POLICY_URL],
        tokenPageUrl = this[ConfigKeys.TOKEN_PAGE_URL],
        genres = this[ConfigKeys.GENRES]?.toEntries(),
        listFreshSeconds = this[ConfigKeys.LIST_FRESH_SECONDS],
        listFullReadSeconds = this[ConfigKeys.LIST_FULL_READ_SECONDS],
        detailsFreshSeconds = this[ConfigKeys.DETAILS_FRESH_SECONDS],
        releasesFreshSeconds = this[ConfigKeys.RELEASES_FRESH_SECONDS],
        bucketCapacity = this[ConfigKeys.BUCKET_CAPACITY],
        bucketRefillMs = this[ConfigKeys.BUCKET_REFILL_MS],
        maxRetries = this[ConfigKeys.MAX_RETRIES],
        backoffSeconds = this[ConfigKeys.BACKOFF_SECONDS]?.toEntries()?.toNumbers(),
        maxRetryAfterSeconds = this[ConfigKeys.MAX_RETRY_AFTER_SECONDS],
        maxPages = this[ConfigKeys.MAX_PAGES],
        maxResultsPerPage = this[ConfigKeys.MAX_RESULTS_PER_PAGE],
        maxFilterPredicates = this[ConfigKeys.MAX_FILTER_PREDICATES],
        maxIdsInOr = this[ConfigKeys.MAX_IDS_IN_OR],
        connectTimeoutSeconds = this[ConfigKeys.CONNECT_TIMEOUT_SECONDS],
        socketTimeoutSeconds = this[ConfigKeys.SOCKET_TIMEOUT_SECONDS],
        callTimeoutSeconds = this[ConfigKeys.CALL_TIMEOUT_SECONDS],
        maxErrorBodyChars = this[ConfigKeys.MAX_ERROR_BODY_CHARS],
    )

private fun MutablePreferences.putAll(values: ConfigValues) {
    put(ConfigKeys.ERROR_SAMPLE_RATE, values.errorSampleRate)
    put(ConfigKeys.MAX_MESSAGE_CHARS, values.maxMessageChars)
    put(ConfigKeys.MAX_ERRORS_PER_PROCESS, values.maxErrorsPerProcess)
    put(ConfigKeys.MIN_SUPPORTED_APP_VERSION, values.minSupportedAppVersion)
    put(ConfigKeys.PRIVACY_POLICY_URL, values.privacyPolicyUrl)
    put(ConfigKeys.TOKEN_PAGE_URL, values.tokenPageUrl)
    put(ConfigKeys.GENRES, values.genres?.joinToString("\n"))
    put(ConfigKeys.LIST_FRESH_SECONDS, values.listFreshSeconds)
    put(ConfigKeys.LIST_FULL_READ_SECONDS, values.listFullReadSeconds)
    put(ConfigKeys.DETAILS_FRESH_SECONDS, values.detailsFreshSeconds)
    put(ConfigKeys.RELEASES_FRESH_SECONDS, values.releasesFreshSeconds)
    put(ConfigKeys.BUCKET_CAPACITY, values.bucketCapacity)
    put(ConfigKeys.BUCKET_REFILL_MS, values.bucketRefillMs)
    put(ConfigKeys.MAX_RETRIES, values.maxRetries)
    put(ConfigKeys.BACKOFF_SECONDS, values.backoffSeconds?.joinToString("\n"))
    put(ConfigKeys.MAX_RETRY_AFTER_SECONDS, values.maxRetryAfterSeconds)
    put(ConfigKeys.MAX_PAGES, values.maxPages)
    put(ConfigKeys.MAX_RESULTS_PER_PAGE, values.maxResultsPerPage)
    put(ConfigKeys.MAX_FILTER_PREDICATES, values.maxFilterPredicates)
    put(ConfigKeys.MAX_IDS_IN_OR, values.maxIdsInOr)
    put(ConfigKeys.CONNECT_TIMEOUT_SECONDS, values.connectTimeoutSeconds)
    put(ConfigKeys.SOCKET_TIMEOUT_SECONDS, values.socketTimeoutSeconds)
    put(ConfigKeys.CALL_TIMEOUT_SECONDS, values.callTimeoutSeconds)
    put(ConfigKeys.MAX_ERROR_BODY_CHARS, values.maxErrorBodyChars)
}

private fun <T : Any> MutablePreferences.put(
    key: Preferences.Key<T>,
    value: T?,
) {
    if (value == null) remove(key) else set(key, value)
}

/** An empty text is an empty list. */
private fun String.toEntries(): List<String> = if (isEmpty()) emptyList() else split('\n')

/** Null when one entry is not a number. */
private fun List<String>.toNumbers(): List<Double>? = map { it.toDoubleOrNull() ?: return null }
