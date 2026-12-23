package org.vndba.data.vnlist.model

import org.vndba.support.vndbmodel.VnId

/** The model of `list_sync`. Every instant is in epoch seconds. */
internal data class ListSyncRecord(
    /** The `id` of the account that the mirror belongs to, for example `u2`. */
    val ownerId: String,
    /** Whether the full read in progress, or else the last one that ended, was allowed to read the private entries. */
    val listRead: Boolean,
    /** The highest `lastmod` up to which every change is saved, or null before the first incremental read. */
    val watermark: Long? = null,
    /** When the full read in progress started, or null when none is in progress. */
    val fullReadStartedAt: Long? = null,
    /** The last id that the full read in progress saved, or null when it saved no page. */
    val fullReadCursor: VnId? = null,
    /** When the last full read that ended had started, or null when none ended. */
    val fullReadAt: Long? = null,
    /** When the last synchronisation that succeeded ended. Null means that the mirror is incomplete. */
    val syncedAt: Long? = null,
)
