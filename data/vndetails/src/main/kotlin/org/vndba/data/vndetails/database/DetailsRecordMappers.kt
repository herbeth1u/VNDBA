@file:Suppress("TooManyFunctions") // Two conversions for each of the 27 records: the list is the contract.

package org.vndba.data.vndetails.database

import org.vndba.data.vndetails.model.Birthday
import org.vndba.data.vndetails.model.BloodType
import org.vndba.data.vndetails.model.CharacterGender
import org.vndba.data.vndetails.model.CharacterReleaseRef
import org.vndba.data.vndetails.model.CharacterRole
import org.vndba.data.vndetails.model.CharacterSex
import org.vndba.data.vndetails.model.CharacterTrait
import org.vndba.data.vndetails.model.CharacterVn
import org.vndba.data.vndetails.model.DevStatus
import org.vndba.data.vndetails.model.Developer
import org.vndba.data.vndetails.model.DeveloperType
import org.vndba.data.vndetails.model.Edition
import org.vndba.data.vndetails.model.ExtLink
import org.vndba.data.vndetails.model.Medium
import org.vndba.data.vndetails.model.Relation
import org.vndba.data.vndetails.model.RelationType
import org.vndba.data.vndetails.model.ReleaseLanguage
import org.vndba.data.vndetails.model.ReleaseMedium
import org.vndba.data.vndetails.model.ReleaseProducer
import org.vndba.data.vndetails.model.ReleaseType
import org.vndba.data.vndetails.model.ReleaseVn
import org.vndba.data.vndetails.model.Resolution
import org.vndba.data.vndetails.model.Screenshot
import org.vndba.data.vndetails.model.ScreenshotRelease
import org.vndba.data.vndetails.model.Spoiler
import org.vndba.data.vndetails.model.StaffEntry
import org.vndba.data.vndetails.model.StaffRole
import org.vndba.data.vndetails.model.TagCategory
import org.vndba.data.vndetails.model.VnCharacter
import org.vndba.data.vndetails.model.VnDetails
import org.vndba.data.vndetails.model.VnRelease
import org.vndba.data.vndetails.model.VnSummary
import org.vndba.data.vndetails.model.VnTag
import org.vndba.data.vndetails.model.VoiceActor
import org.vndba.data.vndetails.model.VoiceActorCharacter
import org.vndba.data.vndetails.model.VoiceActorStaff
import org.vndba.data.vndetails.model.Voicing
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage
import org.vndba.support.vndbmodel.VnTitle
import org.vndba.support.vndbmodel.toRaw

// Model <-> record, for the 27 classes of `DetailsRecords.kt`. Same members, same order. `VnId` goes through its
// number (`VnId(number)` checks it, and an invalid number makes the row corrupt), and `Released` through its canonical
// text (`toRaw()` and `Released.parse`).

// Shared.

internal fun ImageSize.toRecord() = ImageSizeRecord(width, height)

internal fun ImageSizeRecord.toModel() = ImageSize(width, height)

internal fun VnImage.toRecord() =
    VnImageRecord(id, url, thumbnail, size?.toRecord(), thumbnailSize?.toRecord(), sexual, violence, votecount)

internal fun VnImageRecord.toModel() =
    VnImage(id, url, thumbnail, size?.toModel(), thumbnailSize?.toModel(), sexual, violence, votecount)

internal fun VnTitle.toRecord() = VnTitleRecord(lang.code, title, latin, official, main)

internal fun VnTitleRecord.toModel() = VnTitle(Language.of(lang), title, latin, official, main)

internal fun ExtLink.toRecord() = ExtLinkRecord(url, label, name, id)

internal fun ExtLinkRecord.toModel() = ExtLink(url, label, name, id)

private fun String?.toReleased(): Released? = this?.let(Released::parse)

// Details.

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

internal fun ScreenshotRelease.toRecord() = ScreenshotReleaseRecord(id, title)

internal fun ScreenshotReleaseRecord.toModel() = ScreenshotRelease(id, title)

internal fun StaffEntry.toRecord() = StaffEntryRecord(id, aid, eid, name, original, role?.code, note)

internal fun StaffEntryRecord.toModel() =
    StaffEntry(id, aid, eid, name, original, role?.let(StaffRole::of), note)

internal fun VoiceActor.toRecord() = VoiceActorRecord(note, character?.toRecord(), staff?.toRecord())

internal fun VoiceActorRecord.toModel() = VoiceActor(note, character?.toModel(), staff?.toModel())

internal fun VoiceActorCharacter.toRecord() = VoiceActorCharacterRecord(id, name, original, image?.toRecord())

internal fun VoiceActorCharacterRecord.toModel() = VoiceActorCharacter(id, name, original, image?.toModel())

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
        image = image?.toModel(),
    )

internal fun Edition.toRecord() = EditionRecord(eid, lang?.code, name, official)

internal fun EditionRecord.toModel() = Edition(eid, lang?.let(Language::of), name, official)

// Characters.

internal fun Birthday.toRecord() = BirthdayRecord(month, day)

internal fun BirthdayRecord.toModel() = Birthday(month, day)

internal fun VnCharacter.toRecord() =
    VnCharacterRecord(
        id = id,
        name = name,
        original = original,
        aliases = aliases,
        description = description,
        image = image?.toRecord(),
        sex = sex.map { it?.code },
        gender = gender.map { it?.code },
        age = age,
        birthday = birthday?.toRecord(),
        bloodType = bloodType?.code,
        height = height,
        weight = weight,
        bust = bust,
        waist = waist,
        hips = hips,
        cup = cup,
        traits = traits.map { it.toRecord() },
        vns = vns.map { it.toRecord() },
    )

internal fun VnCharacterRecord.toModel() =
    VnCharacter(
        id = id,
        name = name,
        original = original,
        aliases = aliases,
        description = description,
        image = image?.toModel(),
        sex = sex.map { it?.let(CharacterSex::of) },
        gender = gender.map { it?.let(CharacterGender::of) },
        age = age,
        birthday = birthday?.toModel(),
        bloodType = bloodType?.let(BloodType::of),
        height = height,
        weight = weight,
        bust = bust,
        waist = waist,
        hips = hips,
        cup = cup,
        traits = traits.map { it.toModel() },
        vns = vns.map { it.toModel() },
    )

internal fun CharacterTrait.toRecord() = CharacterTraitRecord(id, name, groupId, groupName, spoiler?.code, lie)

internal fun CharacterTraitRecord.toModel() =
    CharacterTrait(id, name, groupId, groupName, spoiler?.let(Spoiler::of), lie)

internal fun CharacterVn.toRecord() = CharacterVnRecord(id.number, role?.code, spoiler?.code, release?.toRecord())

internal fun CharacterVnRecord.toModel() =
    CharacterVn(VnId(id), role?.let(CharacterRole::of), spoiler?.let(Spoiler::of), release?.toModel())

internal fun CharacterReleaseRef.toRecord() = CharacterReleaseRefRecord(id)

internal fun CharacterReleaseRefRecord.toModel() = CharacterReleaseRef(id)

// Releases.

internal fun Resolution.toRecord() = ResolutionRecord(width, height)

internal fun ResolutionRecord.toModel() = Resolution(width, height)

internal fun VnRelease.toRecord() =
    VnReleaseRecord(
        id = id,
        title = title,
        alttitle = alttitle,
        languages = languages.map { it.toRecord() },
        platforms = platforms.map { it.code },
        media = media.map { it.toRecord() },
        released = released.toRaw(),
        minage = minage,
        patch = patch,
        freeware = freeware,
        uncensored = uncensored,
        official = official,
        hasEro = hasEro,
        voiced = voiced?.code,
        resolution = resolution?.toRecord(),
        engine = engine,
        gtin = gtin,
        catalog = catalog,
        notes = notes,
        vns = vns.map { it.toRecord() },
        producers = producers.map { it.toRecord() },
        extlinks = extlinks.map { it.toRecord() },
    )

internal fun VnReleaseRecord.toModel() =
    VnRelease(
        id = id,
        title = title,
        alttitle = alttitle,
        languages = languages.map { it.toModel() },
        platforms = platforms.map(Platform::of),
        media = media.map { it.toModel() },
        released = released.toReleased(),
        minage = minage,
        patch = patch,
        freeware = freeware,
        uncensored = uncensored,
        official = official,
        hasEro = hasEro,
        voiced = voiced?.let(Voicing::of),
        resolution = resolution?.toModel(),
        engine = engine,
        gtin = gtin,
        catalog = catalog,
        notes = notes,
        vns = vns.map { it.toModel() },
        producers = producers.map { it.toModel() },
        extlinks = extlinks.map { it.toModel() },
    )

internal fun ReleaseLanguage.toRecord() = ReleaseLanguageRecord(lang.code, title, latin, mtl, main)

internal fun ReleaseLanguageRecord.toModel() = ReleaseLanguage(Language.of(lang), title, latin, mtl, main)

internal fun ReleaseMedium.toRecord() = ReleaseMediumRecord(medium.code, qty)

internal fun ReleaseMediumRecord.toModel() = ReleaseMedium(Medium.of(medium), qty)

internal fun ReleaseVn.toRecord() = ReleaseVnRecord(id.number, rtype?.code)

internal fun ReleaseVnRecord.toModel() = ReleaseVn(VnId(id), rtype?.let(ReleaseType::of))

internal fun ReleaseProducer.toRecord() = ReleaseProducerRecord(id, name, original, developer, publisher)

internal fun ReleaseProducerRecord.toModel() = ReleaseProducer(id, name, original, developer, publisher)
