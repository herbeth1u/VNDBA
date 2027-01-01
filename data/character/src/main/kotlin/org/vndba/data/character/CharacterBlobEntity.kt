package org.vndba.data.character

import androidx.room3.ColumnInfo
import androidx.room3.Entity

/**
 * One entry of the cache of `:data:character`, stored as a gzip blob. The table keeps its rowid: the rows are large and
 * ARCH-DATA-6 concerns pure junction tables only.
 */
@Suppress("LongParameterList") // One parameter per column of the table.
@Entity(tableName = "character_blob", primaryKeys = ["kind", "owner_id"])
class CharacterBlobEntity(
    /** 0: the characters of a visual novel. 1: one character. */
    val kind: Int,
    /** The number of what the row is about: the one of a `VnId` or of a `CharacterId`, for the kinds 0 and 1. */
    @ColumnInfo(name = "owner_id") val ownerId: Int,
    val format: Int,
    @ColumnInfo(name = "layout_hash") val layoutHash: String,
    /** Epoch seconds of the end of the fetch. */
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long,
    /** Epoch milliseconds. */
    @ColumnInfo(name = "last_accessed_at") val lastAccessedAt: Long,
    val body: ByteArray,
)
