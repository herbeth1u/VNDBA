package org.vndba.data.vndetails

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
@Suppress("TooManyFunctions") // One DAO, one transaction per use case: the queries are the building blocks.
interface VnDetailsDao {
    @Query(
        "SELECT vn_id, section, format, layout_hash, fetched_at, body FROM vn_details_blob " +
            "WHERE vn_id = :vnId AND section = :section",
    )
    suspend fun blob(
        vnId: Int,
        section: Int,
    ): VnDetailsBlobEntity?

    /** The same row as [blob]. A cold flow that emits again after every write to the table, also for another VN. */
    @Query(
        "SELECT vn_id, section, format, layout_hash, fetched_at, body FROM vn_details_blob " +
            "WHERE vn_id = :vnId AND section = :section",
    )
    fun observeBlob(
        vnId: Int,
        section: Int,
    ): Flow<VnDetailsBlobEntity?>

    @Upsert suspend fun upsertBlob(blob: VnDetailsBlobEntity)

    @Upsert suspend fun upsertAccess(access: VnDetailsAccessEntity)

    @Query("UPDATE vn_details_access SET last_accessed_at = :now WHERE vn_id = :vnId")
    suspend fun touch(
        vnId: Int,
        now: Long,
    )

    @Query("DELETE FROM vn_details_blob WHERE vn_id = :vnId AND section = :section")
    suspend fun deleteBlob(
        vnId: Int,
        section: Int,
    )

    @Query("SELECT COUNT(*) FROM vn_details_blob WHERE vn_id = :vnId")
    suspend fun blobCount(vnId: Int): Int

    @Query("SELECT COUNT(*) FROM vn_details_access")
    suspend fun accessCount(): Int

    @Query(
        "SELECT vn_id FROM vn_details_access WHERE vn_id <> :keepVnId " +
            "ORDER BY last_accessed_at ASC, vn_id ASC LIMIT :limit",
    )
    suspend fun oldestAccessed(
        keepVnId: Int,
        limit: Int,
    ): List<Int>

    @Query("DELETE FROM vn_details_blob WHERE vn_id IN (:vnIds)")
    suspend fun deleteBlobsOf(vnIds: List<Int>)

    @Query("DELETE FROM vn_details_access WHERE vn_id IN (:vnIds)")
    suspend fun deleteAccessOf(vnIds: List<Int>)

    @Query("DELETE FROM vn_details_access WHERE vn_id = :vnId")
    suspend fun deleteAccess(vnId: Int)

    @Query("DELETE FROM vn_details_blob")
    suspend fun deleteAllBlobs()

    @Query("DELETE FROM vn_details_access")
    suspend fun deleteAllAccess()

    /** Writes the blob, marks the VN as accessed at [now], then evicts the least recently used VNs above [ceiling]. */
    @Transaction
    suspend fun store(
        blob: VnDetailsBlobEntity,
        now: Long,
        ceiling: Int,
    ) {
        upsertBlob(blob)
        upsertAccess(VnDetailsAccessEntity(blob.vnId, now))
        val excess = accessCount() - ceiling
        if (excess > 0) {
            val victims = oldestAccessed(blob.vnId, excess)
            deleteBlobsOf(victims)
            deleteAccessOf(victims)
        }
    }

    /** Deletes one blob, and the access row of the VN when no blob of that VN remains. */
    @Transaction
    suspend fun discard(
        vnId: Int,
        section: Int,
    ) {
        deleteBlob(vnId, section)
        if (blobCount(vnId) == 0) deleteAccess(vnId)
    }

    /** Erases both tables. */
    @Transaction
    suspend fun clearAll() {
        deleteAllBlobs()
        deleteAllAccess()
    }
}
