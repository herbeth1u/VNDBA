package org.vndba.data.release.database

import kotlinx.serialization.Serializable

// The database models of a release (ARCH-DATA-16): one record per model class, with the same properties in the same
// order and no default value. An identifier is its number and `Released` its canonical text (`toRaw()`). A record that
// gains, loses, renames or retypes a property changes the layout hash of every kind that contains it, with nothing to
// raise by hand (`ReleaseBlobCodec.layoutHash`).

@Serializable
internal data class ExtLinkRecord(
    val url: String,
    val label: String?,
    val name: String?,
    val id: String?,
)

@Serializable
internal data class ResolutionRecord(
    val width: Int,
    val height: Int,
)

@Serializable
internal data class VnReleaseRecord(
    val id: Int,
    val title: String,
    val alttitle: String?,
    val languages: List<ReleaseLanguageRecord>,
    val platforms: List<String>,
    val media: List<ReleaseMediumRecord>,
    val released: String?,
    val minage: Int?,
    val patch: Boolean?,
    val freeware: Boolean?,
    val uncensored: Boolean?,
    val official: Boolean?,
    val hasEro: Boolean?,
    val voiced: Int?,
    val resolution: ResolutionRecord?,
    val engine: String?,
    val gtin: String?,
    val catalog: String?,
    val notes: String?,
    val vns: List<ReleaseVnRecord>,
    val producers: List<ReleaseProducerRecord>,
    val extlinks: List<ExtLinkRecord>,
    val images: List<ReleaseImageRecord>,
)

@Serializable
internal data class ReleaseLanguageRecord(
    val lang: String,
    val title: String?,
    val latin: String?,
    val mtl: Boolean?,
    val main: Boolean?,
)

@Serializable
internal data class ReleaseMediumRecord(
    val medium: String,
    val qty: Int?,
)

@Serializable
internal data class ReleaseVnRecord(
    val id: Int,
    val rtype: String?,
)

@Serializable
internal data class ReleaseProducerRecord(
    val id: String,
    val name: String?,
    val original: String?,
    val developer: Boolean?,
    val publisher: Boolean?,
)

@Serializable
internal data class ReleaseImageRecord(
    val image: VnImageRecord,
    val type: String?,
    val photo: Boolean?,
    val vn: Int?,
    val languages: List<String>,
)

@Serializable
internal data class VnImageRecord(
    val id: String?,
    val url: String?,
    val thumbnail: String?,
    val size: ImageSizeRecord?,
    val thumbnailSize: ImageSizeRecord?,
    val sexual: Double?,
    val violence: Double?,
    val votecount: Int?,
)

@Serializable
internal data class ImageSizeRecord(
    val width: Int,
    val height: Int,
)
