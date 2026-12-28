package org.vndba.data.vnlist.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.vndba.data.vnlist.model.VnListCriteria
import java.io.IOException

/** The only class that reads or writes the file of the sort and the filters (`ARCH-MOD-12`). */
internal class VnListDataStoreDataSource(
    private val store: DataStore<Preferences>,
) {
    /**
     * The stored criteria. When the file cannot be read, the default is emitted and the flow ends: the next collection
     * reads the file again. This failure is not reported, like those of the other files.
     */
    val criteria: Flow<VnListCriteria> =
        store.data
            .catch { failure ->
                if (failure !is IOException) throw failure
                emit(emptyPreferences())
            }.map { it.toVnListCriteria() }
            .distinctUntilChanged()

    /** Replaces the stored criteria in one `edit`. Throws an `IOException` when the file cannot be written. */
    suspend fun update(transform: (VnListCriteria) -> VnListCriteria) {
        store.edit { it.write(transform(it.toVnListCriteria())) }
    }
}
