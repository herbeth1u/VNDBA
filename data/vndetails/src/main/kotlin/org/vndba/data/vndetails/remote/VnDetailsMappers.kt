// One `toModel` per DTO of the module, as contracts 5.6 lists them: the number of functions follows the number of DTOs.
@file:Suppress("TooManyFunctions")

package org.vndba.data.vndetails.remote

import org.vndba.data.vndetails.model.CharacterVns
import org.vndba.data.vndetails.model.CharacterVoice
import org.vndba.data.vndetails.model.DevStatus
import org.vndba.data.vndetails.model.Developer
import org.vndba.data.vndetails.model.DeveloperType
import org.vndba.data.vndetails.model.Edition
import org.vndba.data.vndetails.model.LinkedVn
import org.vndba.data.vndetails.model.Relation
import org.vndba.data.vndetails.model.RelationType
import org.vndba.data.vndetails.model.Screenshot
import org.vndba.data.vndetails.model.ScreenshotRelease
import org.vndba.data.vndetails.model.StaffEntry
import org.vndba.data.vndetails.model.StaffRole
import org.vndba.data.vndetails.model.TagCategory
import org.vndba.data.vndetails.model.VnDetails
import org.vndba.data.vndetails.model.VnSummary
import org.vndba.data.vndetails.model.VnTag
import org.vndba.data.vndetails.model.VoiceActor
import org.vndba.data.vndetails.model.VoiceActorCharacter
import org.vndba.data.vndetails.model.VoiceActorStaff
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.Spoiler
import org.vndba.support.vndbmodel.nullIfBlank
import org.vndba.support.vndbmodel.sizeOf
import org.vndba.support.vndbmodel.toModel

/** The six wrappers disappear: the model holds the lists themselves (contracts 5.6, rule 9). */
internal fun VnDetailsDto.toModel(): VnDetails =
    VnDetails(
        summary = summary.toModel(),
        tags = tags.tags.map { it.toModel() },
        screenshots = screenshots.screenshots.map { it.toModel() },
        staff = staff.staff.map { it.toModel() },
        voiceActors = staff.va.map { it.toModel() },
        relations = relations.relations.map { it.toModel() },
        extlinks = links.extlinks.map { it.toModel() },
        editions = links.editions.map { it.toModel() },
    )

internal fun VnSummaryDto.toModel(): VnSummary =
    VnSummary(
        id = id,
        title = title,
        alttitle = alttitle.nullIfBlank(),
        titles = titles.map { it.toModel() },
        olang = olang?.let(Language::of),
        aliases = aliases,
        description = description,
        image = image?.toModel(),
        released = Released.parse(released),
        languages = languages.map(Language::of),
        platforms = platforms.map(Platform::of),
        devstatus = devstatus?.let(DevStatus::of),
        length = length,
        lengthMinutes = lengthMinutes,
        lengthVotes = lengthVotes,
        rating = rating,
        votecount = votecount,
        average = average,
        developers = developers.map { it.toModel() },
    )

internal fun DeveloperDto.toModel(): Developer =
    Developer(id = id, name = name, original = original, type = type?.let(DeveloperType::of))

internal fun TagDto.toModel(): VnTag =
    VnTag(
        id = id,
        name = name,
        rating = rating,
        spoiler = spoiler?.let(Spoiler::of),
        lie = lie,
        category = category?.let(TagCategory::of),
    )

internal fun ScreenshotDto.toModel(): Screenshot =
    Screenshot(
        id = id,
        url = url,
        thumbnail = thumbnail,
        size = sizeOf(dims),
        thumbnailSize = sizeOf(thumbnailDims),
        sexual = sexual,
        violence = violence,
        votecount = votecount,
        release = release?.toModel(),
    )

internal fun ScreenshotReleaseDto.toModel(): ScreenshotRelease = ScreenshotRelease(id = id, title = title)

internal fun StaffEntryDto.toModel(): StaffEntry =
    StaffEntry(
        id = id,
        aid = aid,
        eid = eid,
        name = name,
        original = original,
        role = role?.let(StaffRole::of),
        note = note,
    )

internal fun VoiceActorDto.toModel(): VoiceActor =
    VoiceActor(note = note, character = character?.toModel(), staff = staff?.toModel())

internal fun VoiceActorCharacterDto.toModel(): VoiceActorCharacter =
    VoiceActorCharacter(id = id, name = name, original = original, image = image?.toModel())

internal fun VoiceActorStaffDto.toModel(): VoiceActorStaff =
    VoiceActorStaff(id = id, aid = aid, name = name, original = original)

internal fun RelationDto.toModel(): Relation =
    Relation(
        id = id,
        title = title,
        alttitle = alttitle.nullIfBlank(),
        relation = RelationType.of(relation),
        relationOfficial = relationOfficial,
        released = Released.parse(released),
        rating = rating,
        olang = olang?.let(Language::of),
        devstatus = devstatus?.let(DevStatus::of),
        length = length,
        lengthMinutes = lengthMinutes,
        image = image?.toModel(),
    )

internal fun EditionDto.toModel(): Edition =
    Edition(eid = eid, lang = lang?.let(Language::of), name = name, official = official)

internal fun LinkedVnDto.toModel(): LinkedVn =
    LinkedVn(
        id = id,
        title = title,
        alttitle = alttitle.nullIfBlank(),
        released = Released.parse(released),
        length = length,
        lengthMinutes = lengthMinutes,
        image = image?.toModel(),
    )

/** The voices of the other characters of each visual novel are left out. */
internal fun List<LinkedVnDto>.toCharacterVns(id: CharacterId): CharacterVns =
    CharacterVns(
        visualNovels = map { it.toModel() },
        voices =
            flatMap { vn ->
                vn.va.filter { it.character?.id == id }.map { voice ->
                    CharacterVoice(vn.id, voice.staff?.name, voice.staff?.original, voice.note)
                }
            },
    )
