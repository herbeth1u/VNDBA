package org.vndba.data.vnlist.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.vndba.support.vndbmodel.ImageDto
import org.vndba.support.vndbmodel.TitleDto
import org.vndba.support.vndbmodel.VnId

/** The body of `GET /ulist_labels?fields=count`. */
@Serializable
internal data class UlistLabelsDto(
    val labels: List<UlistLabelDto> = emptyList(),
)

@Serializable
internal data class UlistLabelDto(
    val id: Int,
    @SerialName("private") val isPrivate: Boolean = false,
    val label: String,
    val count: Int? = null,
)

/** One entry of `POST /ulist` with `LIST_CARD`. `added`, `lastmod` and `voted` are epoch seconds. */
@Serializable
internal data class UlistEntryDto(
    val id: VnId,
    val added: Long,
    val lastmod: Long,
    val voted: Long? = null,
    val vote: Int? = null,
    val notes: String? = null,
    val labels: List<UlistEntryLabelDto> = emptyList(),
    val vn: UlistVnDto,
)

@Serializable
internal data class UlistEntryLabelDto(
    val id: Int,
    val label: String? = null,
)

@Serializable
internal data class UlistVnDto(
    val title: String,
    val alttitle: String? = null,
    val titles: List<TitleDto> = emptyList(),
    val olang: String? = null,
    val image: ImageDto? = null,
    val released: String? = null,
    val length: Int? = null,
    @SerialName("length_minutes") val lengthMinutes: Int? = null,
    @SerialName("length_votes") val lengthVotes: Int? = null,
    val rating: Double? = null,
    val votecount: Int? = null,
)

/** One entry of `POST /ulist` with `LIST_SWEEP`. */
@Serializable
internal data class UlistSweepDto(
    val id: VnId,
    val lastmod: Long,
)
