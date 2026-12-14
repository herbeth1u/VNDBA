package org.vndba.data.vnlist

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

/** The DAO references only the tables of its own module (ARCH-DEP-6). */
@Dao
interface VnListDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVns(vns: List<SampleVnEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLabels(labels: List<SampleLabelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLinks(links: List<SampleVnLabelEntity>)

    @Query("SELECT * FROM sample_vn ORDER BY title, id")
    fun observeVns(): Flow<List<SampleVnEntity>>

    @Query(
        "SELECT v.* FROM sample_vn v " +
            "JOIN sample_vn_label l ON l.vnId = v.id " +
            "WHERE l.labelId = :labelId ORDER BY v.title, v.id",
    )
    suspend fun vnsWithLabel(labelId: Int): List<SampleVnEntity>
}
