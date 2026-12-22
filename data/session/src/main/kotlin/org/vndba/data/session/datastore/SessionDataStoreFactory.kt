package org.vndba.data.session.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesFileSerializer
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.tink.AeadSerializer
import com.google.crypto.tink.Aead
import kotlinx.coroutines.CoroutineScope
import java.io.File

internal const val SESSION_FILE_NAME: String = "session.preferences_pb"

/**
 * Builds the DataStore of the session, whose whole file is encrypted by [aead]. It does no disk access and does not
 * call [aead] until the first read or write (`PROD-7`). A file that is corrupted or that [aead] cannot decrypt is
 * replaced by empty preferences after [onCorruption] ran once.
 */
internal fun createSessionDataStore(
    directory: File,
    scope: CoroutineScope,
    aead: Aead,
    onCorruption: (CorruptionException) -> Unit,
): DataStore<Preferences> =
    DataStoreFactory.create(
        // The file name is the associated data: it binds the encrypted content to this file.
        serializer = AeadSerializer(aead, PreferencesFileSerializer, SESSION_FILE_NAME.encodeToByteArray()),
        corruptionHandler =
            ReplaceFileCorruptionHandler {
                onCorruption(it)
                emptyPreferences()
            },
        scope = scope,
        produceFile = {
            directory.mkdirs()
            File(directory, SESSION_FILE_NAME)
        },
    )
