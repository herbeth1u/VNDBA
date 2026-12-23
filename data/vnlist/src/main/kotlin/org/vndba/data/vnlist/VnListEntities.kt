package org.vndba.data.vnlist

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/** One visual novel of the list: every scalar value of the field set LIST_CARD. The `titles` list is not stored. */
@Entity(tableName = "vn")
data class VnEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val alttitle: String?,
    val olang: String?,
    @ColumnInfo(name = "image_thumbnail") val imageThumbnail: String?,
    @ColumnInfo(name = "image_width") val imageWidth: Int?,
    @ColumnInfo(name = "image_height") val imageHeight: Int?,
    @ColumnInfo(name = "image_sexual") val imageSexual: Double?,
    @ColumnInfo(name = "image_violence") val imageViolence: Double?,
    val released: String?,
    val length: Int?,
    @ColumnInfo(name = "length_minutes") val lengthMinutes: Int?,
    @ColumnInfo(name = "length_votes") val lengthVotes: Int?,
    val rating: Double?,
    val votecount: Int?,
)

/** The state of the entry: what the user wrote. Instants are epoch seconds. */
@Entity(tableName = "ulist")
data class UlistEntity(
    @PrimaryKey @ColumnInfo(name = "vn_id") val vnId: Int,
    val added: Long,
    val lastmod: Long,
    val voted: Long?,
    val vote: Int?,
    val notes: String?,
)

@Entity(tableName = "label")
data class LabelEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "is_private") val isPrivate: Boolean,
    val label: String,
)

/** A pure junction table (`ARCH-DATA-6`). It has no foreign key: the deletes of the DAO keep it consistent. */
@Entity(
    tableName = "ulist_label",
    primaryKeys = ["vn_id", "label_id"],
    indices = [Index("label_id")],
    withoutRowId = true,
)
data class UlistLabelEntity(
    @ColumnInfo(name = "vn_id") val vnId: Int,
    @ColumnInfo(name = "label_id") val labelId: Int,
)

/** The id of the only row of `list_sync`. */
internal const val LIST_SYNC_ROW_ID: Int = 0

/** The bookkeeping of the mirror (`ARCH-DATA-1`): one row, or none. Instants are epoch seconds. */
@Entity(tableName = "list_sync")
data class ListSyncEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "owner_id") val ownerId: String,
    @ColumnInfo(name = "list_read") val listRead: Boolean,
    val watermark: Long?,
    @ColumnInfo(name = "full_read_started_at") val fullReadStartedAt: Long?,
    @ColumnInfo(name = "full_read_cursor") val fullReadCursor: Int?,
    @ColumnInfo(name = "full_read_at") val fullReadAt: Long?,
    @ColumnInfo(name = "synced_at") val syncedAt: Long?,
)
