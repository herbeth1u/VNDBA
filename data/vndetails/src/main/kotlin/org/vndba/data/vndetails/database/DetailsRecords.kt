package org.vndba.data.vndetails.database

import kotlinx.serialization.Serializable

// The database models of the details (ARCH-DATA-16): one record per model class, with the same properties in the same
// order and no default value. `VnId` is its number and `Released` is its canonical text (`toRaw()`). A record that
// gains, loses, renames or retypes a property changes the layout hash of every section that contains it, with nothing
// to raise by hand (`VnDetailsBlobCodec.layoutHash`). Derived members of a model (`displayTitles`) are not stored.

// Shared by the three sections.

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

// The details.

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
    val id: String,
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
    val id: String,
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
    val image: VnImageRecord?,
)

@Serializable
internal data class EditionRecord(
    val eid: Int,
    val lang: String?,
    val name: String,
    val official: Boolean?,
)

// The characters.

@Serializable
internal data class BirthdayRecord(
    val month: Int,
    val day: Int,
)

@Serializable
internal data class VnCharacterRecord(
    val id: String,
    val name: String,
    val original: String?,
    val aliases: List<String>,
    val description: String?,
    val image: VnImageRecord?,
    val sex: List<String?>,
    val gender: List<String?>,
    val age: Int?,
    val birthday: BirthdayRecord?,
    val bloodType: String?,
    val height: Int?,
    val weight: Int?,
    val bust: Int?,
    val waist: Int?,
    val hips: Int?,
    val cup: String?,
    val traits: List<CharacterTraitRecord>,
    val vns: List<CharacterVnRecord>,
)

@Serializable
internal data class CharacterTraitRecord(
    val id: String,
    val name: String,
    val groupId: String?,
    val groupName: String?,
    val spoiler: Int?,
    val lie: Boolean?,
)

@Serializable
internal data class CharacterVnRecord(
    val id: Int,
    val role: String?,
    val spoiler: Int?,
    val release: CharacterReleaseRefRecord?,
)

@Serializable
internal data class CharacterReleaseRefRecord(
    val id: String,
)

// The releases.

@Serializable
internal data class ResolutionRecord(
    val width: Int,
    val height: Int,
)

@Serializable
internal data class VnReleaseRecord(
    val id: String,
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
