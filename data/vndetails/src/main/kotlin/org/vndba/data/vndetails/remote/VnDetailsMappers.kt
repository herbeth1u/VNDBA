// One `toModel` per DTO of the module, as contracts 5.6 lists them: the number of functions follows the number of DTOs.
@file:Suppress("TooManyFunctions")

package org.vndba.data.vndetails.remote

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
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
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.nullIfBlank
import org.vndba.support.vndbmodel.sizeOf
import org.vndba.support.vndbmodel.toModel

private const val PAIR_SIZE = 2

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
        image = image?.toModel(),
    )

internal fun ExtLinkDto.toModel(): ExtLink = ExtLink(url = url, label = label, name = name, id = extLinkIdOf(id))

internal fun EditionDto.toModel(): Edition =
    Edition(eid = eid, lang = lang?.let(Language::of), name = name, official = official)

internal fun CharacterDto.toModel(): VnCharacter =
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
        birthday = birthdayOf(birthday),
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

internal fun CharacterTraitDto.toModel(): CharacterTrait =
    CharacterTrait(
        id = id,
        name = name,
        groupId = groupId,
        groupName = groupName,
        spoiler = spoiler?.let(Spoiler::of),
        lie = lie,
    )

internal fun CharacterVnDto.toModel(): CharacterVn =
    CharacterVn(
        id = id,
        role = role?.let(CharacterRole::of),
        spoiler = spoiler?.let(Spoiler::of),
        release = release?.toModel(),
    )

internal fun CharacterReleaseRefDto.toModel(): CharacterReleaseRef = CharacterReleaseRef(id = id)

internal fun ReleaseDto.toModel(): VnRelease =
    VnRelease(
        id = id,
        title = title,
        alttitle = alttitle.nullIfBlank(),
        languages = languages.map { it.toModel() },
        platforms = platforms.map(Platform::of),
        media = media.map { it.toModel() },
        released = Released.parse(released),
        minage = minage,
        patch = patch,
        freeware = freeware,
        uncensored = uncensored,
        official = official,
        hasEro = hasEro,
        voiced = voiced?.let(Voicing::of),
        resolution = resolutionOf(resolution),
        engine = engine,
        gtin = gtin,
        catalog = catalog,
        notes = notes,
        vns = vns.map { it.toModel() },
        producers = producers.map { it.toModel() },
        extlinks = extlinks.map { it.toModel() },
    )

internal fun ReleaseLanguageDto.toModel(): ReleaseLanguage =
    ReleaseLanguage(lang = Language.of(lang), title = title, latin = latin.nullIfBlank(), mtl = mtl, main = main)

internal fun ReleaseMediumDto.toModel(): ReleaseMedium = ReleaseMedium(medium = Medium.of(medium), qty = qty)

internal fun ReleaseVnDto.toModel(): ReleaseVn = ReleaseVn(id = id, rtype = rtype?.let(ReleaseType::of))

internal fun ReleaseProducerDto.toModel(): ReleaseProducer =
    ReleaseProducer(id = id, name = name, original = original, developer = developer, publisher = publisher)

/** `extlinks.id` is a number for some sites and a string for others: 5 gives "5", "b1" gives "b1". */
private fun extLinkIdOf(id: JsonPrimitive?): String? = if (id == null || id is JsonNull) null else id.content

/** Exactly two elements give the month and the day; any other value gives null. They are kept as they are. */
private fun birthdayOf(list: List<Int>?): Birthday? =
    if (list != null && list.size == PAIR_SIZE) Birthday(month = list[0], day = list[1]) else null

/** A list of exactly two JSON integers gives the size; a text, another count or a decimal gives null. */
private fun resolutionOf(element: JsonElement?): Resolution? {
    val pair = (element as? JsonArray)?.takeIf { it.size == PAIR_SIZE } ?: return null
    val width = pair[0].intOrNull()
    val height = pair[1].intOrNull()
    return if (width != null && height != null) Resolution(width = width, height = height) else null
}

/** The value of a JSON number that is an integer; null for a text, a decimal, a null and any other element. */
private fun JsonElement.intOrNull(): Int? = (this as? JsonPrimitive)?.takeIf { !it.isString }?.content?.toIntOrNull()
