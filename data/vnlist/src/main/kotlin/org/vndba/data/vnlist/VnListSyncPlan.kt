package org.vndba.data.vnlist

import org.vndba.data.vnlist.model.ListSyncRecord
import org.vndba.data.vnlist.model.VnListSyncFailure
import org.vndba.support.vndbmodel.VnId

// The decisions of the synchronisation. Pure functions, no I/O. Every instant is in epoch seconds.

// To migrate to the remote configuration in telemetry lot T5, with these values as the defaults.

/** Age from which an automatic synchronisation is due. */
internal const val FRESH_SECONDS: Long = 300L

/** Age from which a full read is due without the user. */
internal const val FULL_READ_SECONDS: Long = 86_400L

internal sealed interface FullReadPlan {
    data object Skip : FullReadPlan

    data object Restart : FullReadPlan

    /** Goes on after the last saved id, or from the start when no page was saved. */
    data class Resume(
        val after: VnId?,
    ) : FullReadPlan
}

/** Whether an automatic synchronisation can be skipped. A negative age (the clock was set back) is not fresh. */
internal fun isFresh(
    record: ListSyncRecord,
    canReadPrivate: Boolean,
    lastFailure: VnListSyncFailure?,
    now: Long,
): Boolean =
    record.syncedAt != null &&
        record.fullReadStartedAt == null &&
        record.listRead == canReadPrivate &&
        lastFailure == null &&
        now - record.syncedAt in 0 until FRESH_SECONDS

/**
 * What the full read does. An incomplete list is resumed at any age, also for the user: they wait for the missing
 * part, not for the part that is there.
 */
internal fun planFullRead(
    record: ListSyncRecord,
    canReadPrivate: Boolean,
    manual: Boolean,
    now: Long,
): FullReadPlan {
    val samePermission = record.listRead == canReadPrivate
    val readInProgress = record.fullReadStartedAt != null
    // The start of the read in progress, or else of the last one that ended.
    val startedAt = record.fullReadStartedAt ?: record.fullReadAt
    val recentEnough = !manual && startedAt != null && now - startedAt in 0 until FULL_READ_SECONDS
    return when {
        !samePermission -> FullReadPlan.Restart
        readInProgress && (record.syncedAt == null || recentEnough) -> FullReadPlan.Resume(record.fullReadCursor)
        !readInProgress && recentEnough -> FullReadPlan.Skip
        else -> FullReadPlan.Restart
    }
}
