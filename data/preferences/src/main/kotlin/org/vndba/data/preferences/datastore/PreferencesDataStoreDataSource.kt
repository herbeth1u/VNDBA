package org.vndba.data.preferences.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.vndba.data.preferences.model.UserPreferences
import java.io.IOException

/** The only class that reads or writes the file of the preferences (`ARCH-MOD-12`). */
internal class PreferencesDataStoreDataSource(
    private val store: DataStore<Preferences>,
) {
    /**
     * The stored preferences. When the file cannot be read, the defaults are emitted and the flow ends: the next
     * collection reads the file again. This failure is not reported: a report reads the consent in this same file, so
     * it would fail again, without end.
     */
    val preferences: Flow<UserPreferences> =
        store.data
            .catch { failure ->
                if (failure !is IOException) throw failure
                emit(emptyPreferences())
            }.map { it.toUserPreferences() }
            .distinctUntilChanged()

    /** Writes one key in one `edit`. Throws an `IOException` when the file cannot be read or written. */
    suspend fun <T> save(
        key: Preferences.Key<T>,
        value: T,
    ) {
        store.edit { it[key] = value }
    }
}
