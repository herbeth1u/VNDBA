package org.vndba.data.vndetails.database

import kotlinx.serialization.Serializable

// The database models of the details (ARCH-DATA-16): one record per model class, with the same properties in the same
// order and no default value. An identifier is its number and `Released` its canonical text (`toRaw()`). A record that
// gains, loses, renames or retypes a property changes the layout hash of every kind that contains it, with nothing
// to raise by hand (`VnDetailsBlobCodec.layoutHash`). Derived members of a model (`displayTitles`) are not stored.

@Serializable
internal data class ImageSizeRecord(
    val width: Int,
    val height: Int,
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
internal data class VnTitleRecord(
    val lang: String,
    val title: String,
    val latin: String?,
    val official: Boolean,
    val main: Boolean,
)

@Serializable
internal data class ExtLinkRecord(
    val url: String,
    val label: String?,
    val name: String?,
    val id: String?,
)

@Serializable
internal data class VnDetailsRecord(
    val summary: VnSummaryRecord,
    val tags: List<VnTagRecord>,
    val screenshots: List<ScreenshotRecord>,
    val staff: List<StaffEntryRecord>,
    val voiceActors: List<VoiceActorRecord>,
    val relations: List<RelationRecord>,
    val extlinks: List<ExtLinkRecord>,
    val editions: List<EditionRecord>,
)

@Serializable
internal data class VnSummaryRecord(
    val id: Int,
    val title: String,
    val alttitle: String?,
    val titles: List<VnTitleRecord>,
    val olang: String?,
    val aliases: List<String>,
    val description: String?,
    val image: VnImageRecord?,
    val released: String?,
    val languages: List<String>,
    val platforms: List<String>,
    val devstatus: Int?,
    val length: Int?,
    val lengthMinutes: Int?,
    val lengthVotes: Int?,
    val rating: Double?,
    val votecount: Int?,
    val average: Double?,
    val developers: List<DeveloperRecord>,
)

@Serializable
internal data class DeveloperRecord(
    val id: String,
    val name: String,
    val original: String?,
    val type: String?,
)

@Serializable
internal data class VnTagRecord(
    val id: String,
    val name: String,
    val rating: Double?,
    val spoiler: Int?,
    val lie: Boolean?,
    val category: String?,
)

@Serializable
internal data class ScreenshotRecord(
    val id: String?,
    val url: String?,
    val thumbnail: String?,
    val size: ImageSizeRecord?,
    val thumbnailSize: ImageSizeRecord?,
    val sexual: Double?,
    val violence: Double?,
    val votecount: Int?,
    val release: ScreenshotReleaseRecord?,
)

@Serializable
internal data class ScreenshotReleaseRecord(
    val id: Int,
    val title: String?,
)

@Serializable
internal data class StaffEntryRecord(
    val id: String,
    val aid: Int?,
    val eid: Int?,
    val name: String?,
    val original: String?,
    val role: String?,
    val note: String?,
)

@Serializable
internal data class VoiceActorRecord(
    val note: String?,
    val character: VoiceActorCharacterRecord?,
    val staff: VoiceActorStaffRecord?,
)

@Serializable
internal data class VoiceActorCharacterRecord(
    val id: Int,
    val name: String?,
    val original: String?,
    val image: VnImageRecord?,
)

@Serializable
internal data class VoiceActorStaffRecord(
    val id: String,
    val aid: Int?,
    val name: String?,
    val original: String?,
)

@Serializable
internal data class RelationRecord(
    val id: Int,
    val title: String,
    val alttitle: String?,
    val relation: String,
    val relationOfficial: Boolean?,
    val released: String?,
    val rating: Double?,
    val olang: String?,
    val devstatus: Int?,
    val length: Int?,
    val lengthMinutes: Int?,
    val image: VnImageRecord?,
)

@Serializable
internal data class EditionRecord(
    val eid: Int,
    val lang: String?,
    val name: String,
    val official: Boolean?,
)

@Serializable
internal data class LinkedVnRecord(
    val id: Int,
    val title: String,
    val alttitle: String?,
    val released: String?,
    val length: Int?,
    val lengthMinutes: Int?,
    val image: VnImageRecord?,
)

@Serializable
internal data class CharacterVoiceRecord(
    val vnId: Int,
    val name: String?,
    val original: String?,
    val note: String?,
)

@Serializable
internal data class CharacterVnsRecord(
    val visualNovels: List<LinkedVnRecord>,
    val voices: List<CharacterVoiceRecord>,
)
