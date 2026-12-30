package org.vndba.data.vndetails.model

import org.vndba.support.vndbmodel.DisplayTitles
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.LengthBand
import org.vndba.support.vndbmodel.Platform
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage
import org.vndba.support.vndbmodel.VnTitle

// The models of the details of a VN, of its characters and of its releases. Each is built from its DTO by the rule of
// contracts 5.6: same members, same order, only the types change. No model has a serialization annotation (`L2-I16`).

/** The six parts of a VN, flattened: the members of the six response parts, without their wrappers. */
data class VnDetails(
    val summary: VnSummary,
    val tags: List<VnTag>,
    val screenshots: List<Screenshot>,
    val staff: List<StaffEntry>,
    val voiceActors: List<VoiceActor>,
    val relations: List<Relation>,
    val extlinks: List<ExtLink>,
    val editions: List<Edition>,
)

data class VnSummary(
    val id: VnId,
    val title: String,
    val alttitle: String?,
    val titles: List<VnTitle>,
    val olang: Language?,
    val aliases: List<String>,
    val description: String?,
    val image: VnImage?,
    val released: Released?,
    val languages: List<Language>,
    val platforms: List<Platform>,
    val devstatus: DevStatus?,
    val length: Int?,
    val lengthMinutes: Int?,
    val lengthVotes: Int?,
    val rating: Double?,
    val votecount: Int?,
    val average: Double?,
    val developers: List<Developer>,
) {
    /** The two titles to show (`API-FLD-3`). */
    val displayTitles: DisplayTitles = DisplayTitles.of(title, alttitle)

    val lengthBand: LengthBand? = LengthBand.of(length, lengthMinutes)
}

data class Developer(
    val id: String,
    val name: String,
    val original: String?,
    val type: DeveloperType?,
)

data class VnTag(
    val id: String,
    val name: String,
    val rating: Double?,
    val spoiler: Spoiler?,
    val lie: Boolean?,
    val category: TagCategory?,
)

data class Screenshot(
    val id: String?,
    val url: String?,
    val thumbnail: String?,
    val size: ImageSize?,
    val thumbnailSize: ImageSize?,
    val sexual: Double?,
    val violence: Double?,
    val votecount: Int?,
    val release: ScreenshotRelease?,
)

data class ScreenshotRelease(
    val id: String,
    val title: String?,
)

data class StaffEntry(
    val id: String,
    val aid: Int?,
    val eid: Int?,
    val name: String?,
    val original: String?,
    val role: StaffRole?,
    val note: String?,
)

data class VoiceActor(
    val note: String?,
    val character: VoiceActorCharacter?,
    val staff: VoiceActorStaff?,
)

data class VoiceActorCharacter(
    val id: String,
    val name: String?,
    val original: String?,
    val image: VnImage?,
)

data class VoiceActorStaff(
    val id: String,
    val aid: Int?,
    val name: String?,
    val original: String?,
)

/** A related VN. A [relation] outside the five known ones is kept (`API-PIT-9`). */
data class Relation(
    val id: VnId,
    val title: String,
    val alttitle: String?,
    val relation: RelationType,
    val relationOfficial: Boolean?,
    val released: Released?,
    val rating: Double?,
    val olang: Language?,
    val devstatus: DevStatus?,
    val image: VnImage?,
) {
    /** The two titles to show (`API-FLD-3`). */
    val displayTitles: DisplayTitles = DisplayTitles.of(title, alttitle)
}

/** [id] is the text of the identifier that the API gives as a number or as a string, or null. */
data class ExtLink(
    val url: String,
    val label: String?,
    val name: String?,
    val id: String?,
)

data class Edition(
    val eid: Int,
    val lang: Language?,
    val name: String,
    val official: Boolean?,
)

data class Birthday(
    val month: Int,
    val day: Int,
)

data class VnCharacter(
    val id: String,
    val name: String,
    val original: String?,
    val aliases: List<String>,
    val description: String?,
    val image: VnImage?,
    // An element can be null and its position carries the meaning (`API-PIT-2`): `[null, "b"]` is not `["b"]`.
    val sex: List<CharacterSex?>,
    val gender: List<CharacterGender?>,
    val age: Int?,
    val birthday: Birthday?,
    val bloodType: BloodType?,
    val height: Int?,
    val weight: Int?,
    val bust: Int?,
    val waist: Int?,
    val hips: Int?,
    val cup: String?,
    val traits: List<CharacterTrait>,
    val vns: List<CharacterVn>,
)

data class CharacterTrait(
    val id: String,
    val name: String,
    val groupId: String?,
    val groupName: String?,
    val spoiler: Spoiler?,
    val lie: Boolean?,
)

data class CharacterVn(
    val id: VnId,
    val role: CharacterRole?,
    val spoiler: Spoiler?,
    val release: CharacterReleaseRef?,
)

data class CharacterReleaseRef(
    val id: String,
)

data class Resolution(
    val width: Int,
    val height: Int,
)

data class VnRelease(
    val id: String,
    val title: String,
    val alttitle: String?,
    val languages: List<ReleaseLanguage>,
    val platforms: List<Platform>,
    val media: List<ReleaseMedium>,
    val released: Released?,
    val minage: Int?,
    val patch: Boolean?,
    val freeware: Boolean?,
    val uncensored: Boolean?,
    val official: Boolean?,
    val hasEro: Boolean?,
    val voiced: Voicing?,
    val resolution: Resolution?,
    val engine: String?,
    val gtin: String?,
    val catalog: String?,
    val notes: String?,
    val vns: List<ReleaseVn>,
    val producers: List<ReleaseProducer>,
    val extlinks: List<ExtLink>,
)

data class ReleaseLanguage(
    val lang: Language,
    val title: String?,
    val latin: String?,
    val mtl: Boolean?,
    val main: Boolean?,
)

data class ReleaseMedium(
    val medium: Medium,
    val qty: Int?,
)

data class ReleaseVn(
    val id: VnId,
    val rtype: ReleaseType?,
)

data class ReleaseProducer(
    val id: String,
    val name: String?,
    val original: String?,
    val developer: Boolean?,
    val publisher: Boolean?,
)
