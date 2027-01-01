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

// Models for the tests of the records: every property filled, every nullable property null, every list empty.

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
                    release = ScreenshotRelease(ReleaseId(1), "Release"),
                ),
            ),
        staff = listOf(StaffEntry("s1", 1, 2, "Name", "名前", StaffRole.Known.Scenario, "a note")),
        voiceActors =
            listOf(
                VoiceActor(
                    note = "a note",
                    character = VoiceActorCharacter(CharacterId(1), "Nagisa", "渚", fullImage(2)),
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
                    length = 2,
                    lengthMinutes = 300,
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
        screenshots = listOf(Screenshot(null, null, null, null, null, null, null, null, ScreenshotRelease(ReleaseId(1), null))),
        staff = listOf(StaffEntry("s1", null, null, null, null, null, null)),
        voiceActors =
            listOf(
                VoiceActor(null, VoiceActorCharacter(CharacterId(1), null, null, null), VoiceActorStaff("s2", null, null, null)),
                VoiceActor(null, null, null),
            ),
        relations = listOf(Relation(VnId(7), "After Story", null, RelationType.Known.Sequel, null, null, null, null, null, null, null, null)),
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

internal fun fullCharacterVns() =
    CharacterVns(
        visualNovels = RELEASED_STATES.map { LinkedVn(VnId(4), "CLANNAD", "Original", it, 5, 3_600, fullImage()) },
        voices = listOf(CharacterVoice(VnId(4), "Actor", "Original name", "a note")),
    )

internal fun nullCharacterVns() =
    CharacterVns(
        visualNovels = listOf(LinkedVn(VnId(4), "CLANNAD", null, null, null, null, null)),
        voices = listOf(CharacterVoice(VnId(4), null, null, null)),
    )
