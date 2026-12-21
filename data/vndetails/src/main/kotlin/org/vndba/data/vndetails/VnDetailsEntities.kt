package org.vndba.data.vndetails

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * One section of the details of one VN, stored as a gzip blob. The table keeps its rowid: the rows are large and
 * ARCH-DATA-6 concerns pure junction tables only.
 */
@Entity(tableName = "vn_details_blob", primaryKeys = ["vn_id", "section"])
class VnDetailsBlobEntity(
    @ColumnInfo(name = "vn_id") val vnId: Int,
    /** 0 details, 1 characters, 2 releases. */
    val section: Int,
    val format: Int,
    @ColumnInfo(name = "layout_hash") val layoutHash: String,
    /** Epoch seconds of the end of the fetch. */
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long,
    val body: ByteArray,
)

/** The last access of a VN that has at least one blob. Epoch milliseconds. */
@Entity(tableName = "vn_details_access")
data class VnDetailsAccessEntity(
    @PrimaryKey @ColumnInfo(name = "vn_id") val vnId: Int,
    @ColumnInfo(name = "last_accessed_at") val lastAccessedAt: Long,
)
