package org.vndba.support.vndbmodel

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

/**
 * The one nested image shape of every field set: each set fills the members it selects and leaves the others null
 * (`API-PIT-5`: the image itself is nullable where it is used).
 */
@Serializable
data class ImageDto(
    val id: String? = null,
    val url: String? = null,
    val thumbnail: String? = null,
    val dims: List<Int>? = null,
    @SerialName("thumbnail_dims") val thumbnailDims: List<Int>? = null,
    val sexual: Double? = null,
    val violence: Double? = null,
    val votecount: Int? = null,
)

@Serializable
data class TitleDto(
    val lang: String,
    val title: String,
    val latin: String? = null,
    val official: Boolean = false,
    val main: Boolean = false,
)

/** `id` is a number for some sites and a string for others: a primitive, read as text by the mapping. */
@Serializable
data class ExtLinkDto(
    val url: String,
    val label: String? = null,
    val name: String? = null,
    val id: JsonPrimitive? = null,
)
