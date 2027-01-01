@file:Suppress("TooManyFunctions") // Two conversions for each record: the list is the contract.

package org.vndba.data.vndetails.database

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
import org.vndba.support.vndbmodel.ExtLink
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.Spoiler
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage
import org.vndba.support.vndbmodel.VnTitle
import org.vndba.support.vndbmodel.toRaw

// Model <-> record, for the classes of `DetailsRecords.kt`. Same members, same order. An identifier goes through its
// number (`VnId(number)` checks it, and an invalid number makes the row corrupt), and `Released` through its canonical
// text (`toRaw()` and `Released.parse`).

internal fun ImageSize.toRecord() = ImageSizeRecord(width, height)

internal fun ImageSizeRecord.toModel() = ImageSize(width, height)

internal fun VnImage.toRecord() =
    VnImageRecord(id, url, thumbnail, size?.toRecord(), thumbnailSize?.toRecord(), sexual, violence, votecount)

internal fun VnImageRecord.toModel() =
    VnImage(id, url, thumbnail, size?.toModel(), thumbnailSize?.toModel(), sexual, violence, votecount)

internal fun VnTitle.toRecord() = VnTitleRecord(lang.code, title, latin, official, main)

internal fun VnTitleRecord.toModel() = VnTitle(Language.of(lang), title, latin, official, main)

internal fun ExtLinkRecord.toModel() = ExtLink(url, label, name, id)

private fun String?.toReleased(): Released? = this?.let(Released::parse)

internal fun VnDetails.toRecord() =
    VnDetailsRecord(
        summary = summary.toRecord(),
        tags = tags.map { it.toRecord() },
        screenshots = screenshots.map { it.toRecord() },
        staff = staff.map { it.toRecord() },
        voiceActors = voiceActors.map { it.toRecord() },
        relations = relations.map { it.toRecord() },
        extlinks = extlinks.map { it.toRecord() },
        editions = editions.map { it.toRecord() },
    )

internal fun VnDetailsRecord.toModel() =
    VnDetails(
        summary = summary.toModel(),
        tags = tags.map { it.toModel() },
        screenshots = screenshots.map { it.toModel() },
        staff = staff.map { it.toModel() },
        voiceActors = voiceActors.map { it.toModel() },
        relations = relations.map { it.toModel() },
        extlinks = extlinks.map { it.toModel() },
        editions = editions.map { it.toModel() },
    )

internal fun VnSummary.toRecord() =
    VnSummaryRecord(
        id = id.number,
        title = title,
        alttitle = alttitle,
        titles = titles.map { it.toRecord() },
        olang = olang?.code,
        aliases = aliases,
        description = description,
        image = image?.toRecord(),
        released = released.toRaw(),
        languages = languages.map { it.code },
        platforms = platforms.map { it.code },
        devstatus = devstatus?.code,
        length = length,
        lengthMinutes = lengthMinutes,
        lengthVotes = lengthVotes,
        rating = rating,
        votecount = votecount,
        average = average,
        developers = developers.map { it.toRecord() },
    )

internal fun VnSummaryRecord.toModel() =
    VnSummary(
        id = VnId(id),
        title = title,
        alttitle = alttitle,
        titles = titles.map { it.toModel() },
        olang = olang?.let(Language::of),
        aliases = aliases,
        description = description,
        image = image?.toModel(),
        released = released.toReleased(),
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

internal fun Developer.toRecord() = DeveloperRecord(id, name, original, type?.code)

internal fun DeveloperRecord.toModel() = Developer(id, name, original, type?.let(DeveloperType::of))

internal fun VnTag.toRecord() = VnTagRecord(id, name, rating, spoiler?.code, lie, category?.code)

internal fun VnTagRecord.toModel() =
    VnTag(id, name, rating, spoiler?.let(Spoiler::of), lie, category?.let(TagCategory::of))

internal fun Screenshot.toRecord() =
    ScreenshotRecord(
        id = id,
        url = url,
        thumbnail = thumbnail,
        size = size?.toRecord(),
        thumbnailSize = thumbnailSize?.toRecord(),
        sexual = sexual,
        violence = violence,
        votecount = votecount,
        release = release?.toRecord(),
    )

internal fun ScreenshotRecord.toModel() =
    Screenshot(
        id = id,
        url = url,
        thumbnail = thumbnail,
        size = size?.toModel(),
        thumbnailSize = thumbnailSize?.toModel(),
        sexual = sexual,
        violence = violence,
        votecount = votecount,
        release = release?.toModel(),
    )

internal fun ScreenshotRelease.toRecord() = ScreenshotReleaseRecord(id.number, title)

internal fun ScreenshotReleaseRecord.toModel() = ScreenshotRelease(ReleaseId(id), title)

internal fun StaffEntry.toRecord() = StaffEntryRecord(id, aid, eid, name, original, role?.code, note)

internal fun StaffEntryRecord.toModel() = StaffEntry(id, aid, eid, name, original, role?.let(StaffRole::of), note)

internal fun VoiceActor.toRecord() = VoiceActorRecord(note, character?.toRecord(), staff?.toRecord())

internal fun VoiceActorRecord.toModel() = VoiceActor(note, character?.toModel(), staff?.toModel())

internal fun VoiceActorCharacter.toRecord() = VoiceActorCharacterRecord(id.number, name, original, image?.toRecord())

internal fun VoiceActorCharacterRecord.toModel() =
    VoiceActorCharacter(CharacterId(id), name, original, image?.toModel())

internal fun VoiceActorStaff.toRecord() = VoiceActorStaffRecord(id, aid, name, original)

internal fun VoiceActorStaffRecord.toModel() = VoiceActorStaff(id, aid, name, original)

internal fun Relation.toRecord() =
    RelationRecord(
        id = id.number,
        title = title,
        alttitle = alttitle,
        relation = relation.code,
        relationOfficial = relationOfficial,
        released = released.toRaw(),
        rating = rating,
        olang = olang?.code,
        devstatus = devstatus?.code,
        length = length,
        lengthMinutes = lengthMinutes,
        image = image?.toRecord(),
    )

internal fun RelationRecord.toModel() =
    Relation(
        id = VnId(id),
        title = title,
        alttitle = alttitle,
        relation = RelationType.of(relation),
        relationOfficial = relationOfficial,
        released = released.toReleased(),
        rating = rating,
        olang = olang?.let(Language::of),
        devstatus = devstatus?.let(DevStatus::of),
        length = length,
        lengthMinutes = lengthMinutes,
        image = image?.toModel(),
    )

internal fun Edition.toRecord() = EditionRecord(eid, lang?.code, name, official)

internal fun EditionRecord.toModel() = Edition(eid, lang?.let(Language::of), name, official)

internal fun ExtLink.toRecord() = ExtLinkRecord(url, label, name, id)

internal fun LinkedVn.toRecord() =
    LinkedVnRecord(id.number, title, alttitle, released.toRaw(), length, lengthMinutes, image?.toRecord())

internal fun LinkedVnRecord.toModel() =
    LinkedVn(VnId(id), title, alttitle, released.toReleased(), length, lengthMinutes, image?.toModel())

internal fun CharacterVoice.toRecord() = CharacterVoiceRecord(vnId.number, name, original, note)

internal fun CharacterVoiceRecord.toModel() = CharacterVoice(VnId(vnId), name, original, note)

internal fun CharacterVns.toRecord() =
    CharacterVnsRecord(visualNovels.map { it.toRecord() }, voices.map { it.toRecord() })

internal fun CharacterVnsRecord.toModel() = CharacterVns(visualNovels.map { it.toModel() }, voices.map { it.toModel() })
