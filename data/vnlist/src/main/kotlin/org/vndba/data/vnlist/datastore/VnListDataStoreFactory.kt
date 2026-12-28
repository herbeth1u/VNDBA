package org.vndba.data.vnlist.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.CoroutineScope
import java.io.File

internal const val VNLIST_FILE_NAME: String = "vnlist.preferences_pb"

/**
 * Builds the DataStore of the sort and the filters of My VN list. It does no disk access until the first read or write
 * (`PROD-7`). A corrupted file is replaced by empty preferences after [onCorruption] ran.
 */
internal fun createVnListDataStore(
    directory: File,
    scope: CoroutineScope,
    onCorruption: (CorruptionException) -> Unit,
): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        corruptionHandler =
            ReplaceFileCorruptionHandler {
                onCorruption(it)
                emptyPreferences()
            },
        scope = scope,
        produceFile = {
            directory.mkdirs()
            File(directory, VNLIST_FILE_NAME)
        },
    )
