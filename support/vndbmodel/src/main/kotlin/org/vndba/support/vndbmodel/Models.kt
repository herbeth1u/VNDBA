package org.vndba.support.vndbmodel

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

private const val DIMENSIONS_COUNT = 2

/** One page of a list: the items and whether the API has more (`more`). */
data class Page<T>(
    val items: List<T>,
    val hasMore: Boolean,
)

data class ImageSize(
    val width: Int,
    val height: Int,
)

data class VnImage(
    val id: String?,
    val url: String?,
    val thumbnail: String?,
    val size: ImageSize?,
    val thumbnailSize: ImageSize?,
    val sexual: Double?,
    val violence: Double?,
    val votecount: Int?,
)

data class VnTitle(
    val lang: Language,
    val title: String,
    val latin: String?,
    val official: Boolean,
    val main: Boolean,
)

/** [id] is the text of the identifier that the API gives as a number or as a string, or null. */
data class ExtLink(
    val url: String,
    val label: String?,
    val name: String?,
    val id: String?,
)

/** `ImageDto.dims` and `thumbnail_dims`: null unless the list has exactly two elements. */
fun sizeOf(dims: List<Int>?): ImageSize? =
    if (dims != null &&
        dims.size == DIMENSIONS_COUNT
    ) {
        ImageSize(dims[0], dims[1])
    } else {
        null
    }

fun ImageDto.toModel(): VnImage =
    VnImage(
        id = id,
        url = url,
        thumbnail = thumbnail,
        size = sizeOf(dims),
        thumbnailSize = sizeOf(thumbnailDims),
        sexual = sexual,
        violence = violence,
        votecount = votecount,
    )

fun TitleDto.toModel(): VnTitle =
    VnTitle(
        lang = Language.of(lang),
        title = title,
        latin = latin.nullIfBlank(),
        official = official,
        main = main,
    )

fun ExtLinkDto.toModel(): ExtLink = ExtLink(url = url, label = label, name = name, id = extLinkIdOf(id))

/** `extlinks.id` is a number for some sites and a string for others: 5 gives "5", "b1" gives "b1". */
private fun extLinkIdOf(id: JsonPrimitive?): String? = if (id == null || id is JsonNull) null else id.content
