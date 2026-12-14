package org.vndba.data.vnlist

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Placeholder entities of the skeleton. They give the architecture tests and the DAO test something to target and
 * are not the schema of the list, which arrives with lot L3.
 */
@Entity(tableName = "sample_vn")
data class SampleVnEntity(
    @PrimaryKey val id: String,
    val title: String,
)

@Entity(tableName = "sample_label")
data class SampleLabelEntity(
    @PrimaryKey val id: Int,
    val name: String,
)

/** A pure junction table: `withoutRowId = true` is mandatory and tested (ARCH-DATA-6). */
@Entity(
    tableName = "sample_vn_label",
    primaryKeys = ["vnId", "labelId"],
    indices = [Index("labelId")],
    withoutRowId = true,
)
data class SampleVnLabelEntity(
    val vnId: String,
    val labelId: Int,
)
