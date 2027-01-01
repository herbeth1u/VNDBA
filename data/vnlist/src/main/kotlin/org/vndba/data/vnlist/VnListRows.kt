package org.vndba.data.vnlist

import androidx.room3.ColumnInfo

/** One line of the list: the join of `ulist` and `vn`, with the label ids of the entry joined by commas. */
data class VnListRow(
    val id: Int,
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
    val vote: Int?,
    val voted: Long?,
    val added: Long,
    val lastmod: Long,
    val notes: String?,
    @ColumnInfo(name = "label_ids") val labelIds: String?,
)

/** What the user wrote about one entry, with its label ids joined by commas. */
data class VnListEntryRow(
    val vote: Int?,
    val notes: String?,
    @ColumnInfo(name = "label_ids") val labelIds: String?,
)

/** The same as [VnListEntryRow], for one entry of a set. */
data class VnListLinkedEntryRow(
    @ColumnInfo(name = "vn_id") val vnId: Int,
    val vote: Int?,
    val notes: String?,
    @ColumnInfo(name = "label_ids") val labelIds: String?,
)

data class LabelRow(
    val id: Int,
    @ColumnInfo(name = "is_private") val isPrivate: Boolean,
    val label: String,
    @ColumnInfo(name = "entry_count") val entryCount: Int,
)
