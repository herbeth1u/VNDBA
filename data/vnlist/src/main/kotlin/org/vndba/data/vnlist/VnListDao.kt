package org.vndba.data.vnlist

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/** The number of ids in one `IN (...)` list of a delete. */
internal const val DELETE_CHUNK_SIZE: Int = 500

/** The DAO references only the tables of its own module (ARCH-DEP-6). No read query uses `SELECT *` (ARCH-DATA-15). */
@Suppress("TooManyFunctions") // The contract of lot L3 lists every statement: one function per query.
@Dao
interface VnListDao {
    @Upsert
    suspend fun upsertVns(vns: List<VnEntity>)

    @Upsert
    suspend fun upsertUlist(entries: List<UlistEntity>)

    @Upsert
    suspend fun upsertLabels(labels: List<LabelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUlistLabels(links: List<UlistLabelEntity>)

    @Query("DELETE FROM ulist_label WHERE vn_id IN (:vnIds)")
    suspend fun deleteUlistLabelsOf(vnIds: List<Int>)

    @Query("DELETE FROM ulist WHERE vn_id IN (:vnIds)")
    suspend fun deleteUlistOf(vnIds: List<Int>)

    @Query("DELETE FROM vn WHERE id IN (:vnIds)")
    suspend fun deleteVnsOf(vnIds: List<Int>)

    @Query("DELETE FROM label WHERE id NOT IN (:ids)")
    suspend fun deleteLabelsNotIn(ids: List<Int>)

    @Query("DELETE FROM label")
    suspend fun deleteAllLabels()

    @Query("DELETE FROM ulist_label")
    suspend fun deleteAllUlistLabels()

    @Query("DELETE FROM ulist")
    suspend fun deleteAllUlist()

    @Query("DELETE FROM vn")
    suspend fun deleteAllVns()

    @Query("SELECT vn_id FROM ulist ORDER BY vn_id")
    suspend fun entryIds(): List<Int>

    @Query("SELECT MAX(lastmod) FROM ulist")
    suspend fun highestLastmod(): Long?

    @Query("SELECT COUNT(*) FROM ulist")
    suspend fun entryCount(): Int

    @Query(
        """
        SELECT v.id AS id, v.title AS title, v.alttitle AS alttitle, v.olang AS olang,
               v.image_thumbnail AS image_thumbnail, v.image_width AS image_width, v.image_height AS image_height,
               v.image_sexual AS image_sexual, v.image_violence AS image_violence, v.released AS released,
               v.length AS length, v.length_minutes AS length_minutes, v.length_votes AS length_votes,
               v.rating AS rating, v.votecount AS votecount,
               u.vote AS vote, u.voted AS voted, u.added AS added, u.lastmod AS lastmod, u.notes AS notes,
               (SELECT group_concat(ul.label_id) FROM ulist_label ul WHERE ul.vn_id = u.vn_id) AS label_ids
        FROM ulist u JOIN vn v ON v.id = u.vn_id
        ORDER BY u.vn_id
        """,
    )
    fun observeCards(): Flow<List<VnListRow>>

    @Query(
        """
        SELECT l.id AS id, l.is_private AS is_private, l.label AS label,
               (SELECT COUNT(*) FROM ulist_label ul WHERE ul.label_id = l.id) AS entry_count
        FROM label l
        ORDER BY l.id
        """,
    )
    fun observeLabels(): Flow<List<LabelRow>>

    /** Replaces the label links of every entry of [entries], then writes the rows. One transaction. */
    @Transaction
    suspend fun saveEntries(
        vns: List<VnEntity>,
        entries: List<UlistEntity>,
        links: List<UlistLabelEntity>,
    ) {
        upsertVns(vns)
        upsertUlist(entries)
        entries.map { it.vnId }.chunked(DELETE_CHUNK_SIZE).forEach { deleteUlistLabelsOf(it) }
        insertUlistLabels(links)
    }

    /** Removes the entries, their VN rows and their label links. One transaction. */
    @Transaction
    suspend fun deleteEntries(vnIds: List<Int>) {
        vnIds.chunked(DELETE_CHUNK_SIZE).forEach {
            deleteUlistLabelsOf(it)
            deleteUlistOf(it)
            deleteVnsOf(it)
        }
    }

    /** After the call, the table `label` holds exactly [labels]. One transaction. */
    @Transaction
    suspend fun replaceLabels(labels: List<LabelEntity>) {
        if (labels.isEmpty()) {
            deleteAllLabels()
        } else {
            upsertLabels(labels)
            deleteLabelsNotIn(labels.map { it.id })
        }
    }

    /** Empties the four tables. One transaction. */
    @Transaction
    suspend fun clearList() {
        deleteAllUlistLabels()
        deleteAllUlist()
        deleteAllVns()
        deleteAllLabels()
    }
}
