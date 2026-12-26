package org.vndba.data.config

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.vndba.data.config.datastore.ConfigDataStoreDataSource
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.config.remote.ConfigRemoteDataSource

/** The remote configuration: the stored values to observe, and one function that brings them up to date. */
class RemoteConfigRepository internal constructor(
    private val remote: ConfigRemoteDataSource,
    private val local: ConfigDataStoreDataSource,
) {
    private val mutex = Mutex()

    /** Guarded by [mutex]. */
    private var refreshed = false

    /** The stored values, or the default of each one that is absent. Never fails. Needs no consent and no network. */
    val config: Flow<RemoteConfig> = local.config

    /**
     * Reads the flags of the server once per process and stores them. After an answer that is not usable, the stored
     * values stay and the next call asks again. Throws an `IOException` when the file cannot be written.
     */
    suspend fun refresh() {
        mutex.withLock {
            if (refreshed) return
            val values = remote.fetch()
            // The server answers without any flag when its quota is reached: this must not erase the stored values.
            if (values != null && !values.isEmpty) {
                local.replace(values)
                refreshed = true
            }
        }
    }
}
