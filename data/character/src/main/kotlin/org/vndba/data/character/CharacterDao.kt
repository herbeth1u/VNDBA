package org.vndba.data.character

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CharacterDao {
    @Query(
        "SELECT kind, owner_id, format, layout_hash, fetched_at, last_accessed_at, body FROM character_blob " +
            "WHERE kind = :kind AND owner_id = :ownerId",
    )
    suspend fun blob(
        kind: Int,
        ownerId: Int,
    ): CharacterBlobEntity?

    /** The same row as [blob]. A cold flow that emits again after every write to the table, [touch] included. */
    @Query(
        "SELECT kind, owner_id, format, layout_hash, fetched_at, last_accessed_at, body FROM character_blob " +
            "WHERE kind = :kind AND owner_id = :ownerId",
    )
    fun observeBlob(
        kind: Int,
        ownerId: Int,
    ): Flow<CharacterBlobEntity?>

    @Upsert suspend fun upsert(blob: CharacterBlobEntity)

    @Query("UPDATE character_blob SET last_accessed_at = :now WHERE kind = :kind AND owner_id = :ownerId")
    suspend fun touch(
        kind: Int,
        ownerId: Int,
        now: Long,
    )

    @Query("DELETE FROM character_blob WHERE kind = :kind AND owner_id = :ownerId")
    suspend fun delete(
        kind: Int,
        ownerId: Int,
    )

    /**
     * Keeps, for this [kind], the [ceiling] rows with the highest `last_accessed_at`; on a tie, the highest `owner_id`.
     */
    @Query(
        "DELETE FROM character_blob WHERE kind = :kind AND owner_id NOT IN " +
            "(SELECT owner_id FROM character_blob WHERE kind = :kind " +
            "ORDER BY last_accessed_at DESC, owner_id DESC LIMIT :ceiling)",
    )
    suspend fun trim(
        kind: Int,
        ceiling: Int,
    )

    @Query("DELETE FROM character_blob")
    suspend fun deleteAll()

    /** [upsert], then [trim] of its kind, in one transaction. */
    @Transaction
    suspend fun store(
        blob: CharacterBlobEntity,
        ceiling: Int,
    ) {
        upsert(blob)
        trim(blob.kind, ceiling)
    }
}
