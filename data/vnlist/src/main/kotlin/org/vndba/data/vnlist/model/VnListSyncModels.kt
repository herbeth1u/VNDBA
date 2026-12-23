package org.vndba.data.vnlist.model

import java.time.Instant

/** Why a synchronisation is asked for. */
enum class VnListSyncTrigger {
    /** The app decides: a start, a login, a return to the foreground. Skipped while the list is fresh. */
    Automatic,

    /** The user asks: always runs, and reads the whole list. */
    Manual,
}

/** Why the last synchronisation failed. */
enum class VnListSyncFailure { Offline, RateLimited, Server, Unexpected }

/** What a screen knows of the synchronisation. */
data class VnListSyncState(
    val isSyncing: Boolean,
    /** When the last synchronisation that succeeded ended. Null means that the local list is incomplete. */
    val lastSyncedAt: Instant?,
    /** The failure of the last synchronisation of this process, or null after a success. */
    val failure: VnListSyncFailure?,
)
