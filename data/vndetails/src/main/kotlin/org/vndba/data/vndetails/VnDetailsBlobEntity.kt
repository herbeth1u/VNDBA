package org.vndba.data.vndetails

import androidx.room3.ColumnInfo
import androidx.room3.Entity

/**
 * One entry of the cache of `:data:vndetails`, stored as a gzip blob. The table keeps its rowid: the rows are large and
 * ARCH-DATA-6 concerns pure junction tables only.
 */
@Suppress("LongParameterList") // One parameter per column of the table.
@Entity(tableName = "vn_details_blob", primaryKeys = ["kind", "owner_id"])
class VnDetailsBlobEntity(
    /** 0: the details of a visual novel. 1: the VNs of a character, with its voices. 2: the VNs of a release. */
    val kind: Int,
    /** The number of what the row is about: of a `VnId`, a `CharacterId` or a `ReleaseId`, for the kinds 0, 1 and 2. */
    @ColumnInfo(name = "owner_id") val ownerId: Int,
    val format: Int,
    @ColumnInfo(name = "layout_hash") val layoutHash: String,
    /** Epoch seconds of the end of the fetch. */
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long,
    /** Epoch milliseconds. */
    @ColumnInfo(name = "last_accessed_at") val lastAccessedAt: Long,
    val body: ByteArray,
)
