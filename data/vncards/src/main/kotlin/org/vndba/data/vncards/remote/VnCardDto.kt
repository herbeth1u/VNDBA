package org.vndba.data.vncards.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.vndba.support.vndbmodel.ImageDto
import org.vndba.support.vndbmodel.VnId

/** One entry of `POST /vn` with [RANK_CARD]. Every member the API may omit or null is nullable (`API-FLD-2`). */
@Serializable
internal data class VnCardDto(
    val id: VnId,
    val title: String,
    val alttitle: String? = null,
    val olang: String? = null,
    val image: ImageDto? = null,
    val released: String? = null,
    val rating: Double? = null,
    val votecount: Int? = null,
    @SerialName("length_minutes") val lengthMinutes: Int? = null,
    val length: Int? = null,
)
