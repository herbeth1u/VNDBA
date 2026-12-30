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

// Models for the tests of the records: every property filled, every nullable property null, every list empty. The
// three variants of one class cover the 27 records of `DetailsRecords.kt`.

/** The five states of `Released` and null (`API-PIT-3`). */
internal val RELEASED_STATES: List<Released?> =
    listOf(
        Released.Tba,
        Released.YearOnly(999),
        Released.YearAndMonth(2022, 12),
        Released.FullDate(2022, 12, 31),
        Released.Unrecognised("unknown-date"),
        null,
    )

internal fun fullImage(seed: Int = 1) =
    VnImage(
        id = "cv$seed",
        url = "https://example.invalid/i/$seed.jpg",
        thumbnail = "https://example.invalid/t/$seed.jpg",
        size = ImageSize(800, 600),
        thumbnailSize = ImageSize(256, 192),
        sexual = 0.5,
        violence = 1.0,
        votecount = 7,
    )

private val FULL_LINK = ExtLink("https://example.invalid/l", "Label", "name", "123")
private val NULL_LINK = ExtLink("https://example.invalid/l", null, null, null)

private fun fullSummary(released: Released?) =
    VnSummary(
        id = VnId(4),
        title = "CLANNAD",
        alttitle = "クラナド",
        titles = listOf(VnTitle(Language.Known.Japanese, "クラナド", "Clannad", official = true, main = true)),
        olang = Language.Known.Japanese,
        aliases = listOf("a", "b"),
        description = "A description with \"quotes\", a newline\nand emoji 😀.",
        image = fullImage(),
        released = released,
        languages = listOf(Language.Known.Japanese, Language.Unrecognised("xx")),
        platforms = listOf(Platform.Known.Windows, Platform.Unrecognised("abc")),
        devstatus = DevStatus.Known.Finished,
        length = 5,
        lengthMinutes = 3600,
        lengthVotes = 10,
        rating = 85.5,
        votecount = 100,
        average = 86.25,
        developers = listOf(Developer("p1", "Key", "キー", DeveloperType.Known.Company)),
    )

internal fun fullDetails(released: Released? = Released.FullDate(2004, 6, 25)) =
    VnDetails(
        summary = fullSummary(released),
        tags = listOf(VnTag("g1", "Drama", 2.5, Spoiler.Known.Minor, lie = false, category = TagCategory.Unrecognised("zzz"))),
        screenshots =
            listOf(
                Screenshot(
                    id = "sf1",
                    url = "https://example.invalid/s.jpg",
                    thumbnail = "https://example.invalid/st.jpg",
                    size = ImageSize(1280, 720),
                    thumbnailSize = ImageSize(256, 144),
                    sexual = 0.0,
                    violence = 0.0,
                    votecount = 3,
                    release = ScreenshotRelease("r1", "Release"),
                ),
            ),
        staff = listOf(StaffEntry("s1", 1, 2, "Name", "名前", StaffRole.Known.Scenario, "a note")),
        voiceActors =
            listOf(
                VoiceActor(
                    note = "a note",
                    character = VoiceActorCharacter("c1", "Nagisa", "渚", fullImage(2)),
                    staff = VoiceActorStaff("s2", 5, "Actor", "声優"),
                ),
            ),
        relations =
            listOf(
                Relation(
                    id = VnId(7),
                    title = "After Story",
                    alttitle = "アフター",
                    relation = RelationType.Unrecognised("zzz"),
                    relationOfficial = true,
                    released = released,
                    rating = 80.0,
                    olang = Language.Known.Japanese,
                    devstatus = DevStatus.Known.Finished,
                    image = fullImage(3),
                ),
            ),
        extlinks = listOf(FULL_LINK),
        editions = listOf(Edition(1, Language.Known.English, "Edition", official = true)),
    )

internal fun nullDetails() =
    VnDetails(
        summary =
            VnSummary(
                id = VnId(4),
                title = "CLANNAD",
                alttitle = null,
                titles = emptyList(),
                olang = null,
                aliases = emptyList(),
                description = null,
                image = null,
                released = null,
                languages = emptyList(),
                platforms = emptyList(),
                devstatus = null,
                length = null,
                lengthMinutes = null,
                lengthVotes = null,
                rating = null,
                votecount = null,
                average = null,
                developers = listOf(Developer("p1", "Key", null, null)),
            ),
        tags = listOf(VnTag("g1", "Drama", null, null, null, null)),
        screenshots = listOf(Screenshot(null, null, null, null, null, null, null, null, ScreenshotRelease("r1", null))),
        staff = listOf(StaffEntry("s1", null, null, null, null, null, null)),
        voiceActors =
            listOf(
                VoiceActor(null, VoiceActorCharacter("c1", null, null, null), VoiceActorStaff("s2", null, null, null)),
                VoiceActor(null, null, null),
            ),
        relations = listOf(Relation(VnId(7), "After Story", null, RelationType.Known.Sequel, null, null, null, null, null, null)),
        extlinks = listOf(NULL_LINK),
        editions = listOf(Edition(1, null, "Edition", null)),
    )

internal fun emptyDetails() =
    VnDetails(
        summary = nullDetails().summary,
        tags = emptyList(),
        screenshots = emptyList(),
        staff = emptyList(),
        voiceActors = emptyList(),
        relations = emptyList(),
        extlinks = emptyList(),
        editions = emptyList(),
    )

internal fun fullCharacter() =
    VnCharacter(
        id = "c1",
        name = "Nagisa",
        original = "渚",
        aliases = listOf("Nagi"),
        description = "A character.",
        image = fullImage(),
        sex = listOf(null, CharacterSex.Known.Female),
        gender = listOf(CharacterGender.Known.Female),
        age = 17,
        birthday = Birthday(12, 24),
        bloodType = BloodType.Known.A,
        height = 150,
        weight = 45,
        bust = 80,
        waist = 55,
        hips = 82,
        cup = "b",
        traits = listOf(CharacterTrait("i1", "Shy", "g1", "Personality", Spoiler.Known.None, lie = false)),
        vns = listOf(CharacterVn(VnId(4), CharacterRole.Known.Protagonist, Spoiler.Unrecognised(9), CharacterReleaseRef("r1"))),
    )

internal fun nullCharacter() =
    VnCharacter(
        id = "c1",
        name = "Nagisa",
        original = null,
        aliases = emptyList(),
        description = null,
        image = null,
        sex = emptyList(),
        gender = emptyList(),
        age = null,
        birthday = null,
        bloodType = null,
        height = null,
        weight = null,
        bust = null,
        waist = null,
        hips = null,
        cup = null,
        traits = listOf(CharacterTrait("i1", "Shy", null, null, null, null)),
        vns = listOf(CharacterVn(VnId(4), null, null, null)),
    )

internal fun fullRelease(released: Released? = Released.FullDate(2004, 6, 25)) =
    VnRelease(
        id = "r1",
        title = "CLANNAD",
        alttitle = "クラナド",
        languages = listOf(ReleaseLanguage(Language.Known.Japanese, "クラナド", "Clannad", mtl = false, main = true)),
        platforms = listOf(Platform.Known.Windows, Platform.Unrecognised("abc")),
        media = listOf(ReleaseMedium(Medium.Known.Dvd, 2)),
        released = released,
        minage = 18,
        patch = false,
        freeware = false,
        uncensored = true,
        official = true,
        hasEro = true,
        voiced = Voicing.Known.FullyVoiced,
        resolution = Resolution(1280, 720),
        engine = "Engine",
        gtin = "4988000000000",
        catalog = "KEY-1",
        notes = "A note.",
        vns = listOf(ReleaseVn(VnId(4), ReleaseType.Known.Complete)),
        producers = listOf(ReleaseProducer("p1", "Key", "キー", developer = true, publisher = true)),
        extlinks = listOf(FULL_LINK),
    )

internal fun nullRelease() =
    VnRelease(
        id = "r1",
        title = "CLANNAD",
        alttitle = null,
        languages = listOf(ReleaseLanguage(Language.Known.Japanese, null, null, null, null)),
        platforms = emptyList(),
        media = listOf(ReleaseMedium(Medium.Known.Dvd, null)),
        released = null,
        minage = null,
        patch = null,
        freeware = null,
        uncensored = null,
        official = null,
        hasEro = null,
        voiced = null,
        resolution = null,
        engine = null,
        gtin = null,
        catalog = null,
        notes = null,
        vns = listOf(ReleaseVn(VnId(4), null)),
        producers = listOf(ReleaseProducer("p1", null, null, null, null)),
        extlinks = listOf(NULL_LINK),
    )

internal fun emptyRelease() = nullRelease().copy(languages = emptyList(), media = emptyList(), vns = emptyList(), producers = emptyList(), extlinks = emptyList())
