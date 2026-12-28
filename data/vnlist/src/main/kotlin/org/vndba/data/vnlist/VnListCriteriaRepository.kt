package org.vndba.data.vnlist

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.vnlist.datastore.VnListDataStoreDataSource
import org.vndba.data.vnlist.model.VnListCriteria
import java.io.IOException

/**
 * The sort and the filters of My VN list. The file is the source of truth. The first use in a process removes the
 * filters when "Reset filters at startup" is on.
 */
class VnListCriteriaRepository internal constructor(
    private val local: VnListDataStoreDataSource,
    private val preferencesRepository: PreferencesRepository,
) {
    private val mutex = Mutex()

    /** Guarded by [mutex]. */
    private var isStarted = false

    /** The stored criteria, or the default. It always emits, and a file that cannot be read never makes it fail. */
    val criteria: Flow<VnListCriteria> =
        flow {
            resetOnce()
            emitAll(local.criteria)
        }

    /** Stores the result of [transform]. Throws an `IOException` when the file cannot be written. */
    suspend fun update(transform: (VnListCriteria) -> VnListCriteria) {
        resetOnce()
        local.update(transform)
    }

    /** Removes every filter and keeps the sort: used when the list is erased. Throws like [update]. */
    suspend fun clearFilters() = local.update { it.withoutFilters() }

    /** Before every read and every write, so a filter that is chosen in this process is never erased by its start. */
    private suspend fun resetOnce() =
        mutex.withLock {
            if (isStarted) return@withLock
            if (preferencesRepository.preferences.first().resetFiltersAtStartup) {
                try {
                    clearFilters()
                } catch (_: IOException) {
                    // The filters stay, and the next use tries again. The first choice of the user meets the same
                    // failure, and that one is reported.
                    return@withLock
                }
            }
            isStarted = true
        }
}
