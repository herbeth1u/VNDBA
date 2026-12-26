package org.vndba.data.telemetry.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.util.UUID

/** A key and its type never change: they are in the files of the users. */
private val ANONYMOUS_ID = stringPreferencesKey("anonymous_id")

/** The only class that reads or writes the file of the telemetry (`ARCH-MOD-12`). */
internal class TelemetryDataStoreDataSource(
    private val store: DataStore<Preferences>,
) {
    /**
     * The stored text, or null when there is none or when the file cannot be read. This failure is not reported: a
     * report reads this file.
     */
    suspend fun anonymousId(): String? =
        try {
            store.data.first()[ANONYMOUS_ID]
        } catch (_: IOException) {
            null
        }

    /**
     * In one `edit`: keeps the valid UUID that is there, or else writes [candidate]. Returns what the file holds.
     * Throws an `IOException` when the file cannot be written.
     */
    suspend fun keepOrStore(candidate: String): String {
        val stored =
            store.edit {
                val current = it[ANONYMOUS_ID]
                if (current == null || !isUuid(current)) it[ANONYMOUS_ID] = candidate
            }
        return stored[ANONYMOUS_ID] ?: candidate
    }
}

/** Whether `UUID.fromString` accepts [text], as the backend that reads the identifier does. */
internal fun isUuid(text: String): Boolean = runCatching { UUID.fromString(text) }.isSuccess
