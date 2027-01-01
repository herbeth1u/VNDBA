package org.vndba.data.vndetails.model

import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.DisplayTitles
import org.vndba.support.vndbmodel.ExtLink
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.LengthBand
import org.vndba.support.vndbmodel.Platform
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.Spoiler
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage
import org.vndba.support.vndbmodel.VnTitle

// The models of the details of a VN. Each is built from its DTO by the rule of contracts 5.6: same members, same order,
// only the types change. No model has a serialization annotation (`L2-I16`).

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
    val id: ReleaseId,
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
    val id: CharacterId,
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

/** A related VN. A [relation] outside the known ones is kept (`API-PIT-9`). */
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
    val length: Int?,
    val lengthMinutes: Int?,
    val image: VnImage?,
) {
    /** The two titles to show (`API-FLD-3`). */
    val displayTitles: DisplayTitles = DisplayTitles.of(title, alttitle)

    val lengthBand: LengthBand? = LengthBand.of(length, lengthMinutes)
}

data class Edition(
    val eid: Int,
    val lang: Language?,
    val name: String,
    val official: Boolean?,
)
