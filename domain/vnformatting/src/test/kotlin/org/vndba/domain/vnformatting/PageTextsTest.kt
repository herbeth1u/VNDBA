package org.vndba.domain.vnformatting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.core.network.NetworkException
import org.vndba.data.character.model.Birthday
import org.vndba.data.character.model.BloodType
import org.vndba.data.character.model.CharacterGender
import org.vndba.data.character.model.CharacterSex
import org.vndba.data.character.model.VnCharacter
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.release.model.ReleaseLanguage
import org.vndba.data.release.model.ReleaseProducer
import org.vndba.data.release.model.ReleaseType
import org.vndba.data.release.model.VnRelease
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.page.PortraitUi
import org.vndba.domain.designsystem.page.SpoilerChoice
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnImage
import java.io.IOException

class PageTextsTest {
    @Test
    fun theFailureOfEachPage() {
        val names = mapOf(FailedPage.VisualNovel to "visual novel", FailedPage.Character to "character", FailedPage.Release to "release")
        for (page in FailedPage.entries) {
            val start = "This ${names[page]} is not saved on this device."

            fun message(
                exception: Exception,
                hasCopy: Boolean,
            ) = pageFailureUi(exception, page, hasCopy).message.inEnglish()
            val offline = NetworkException.Offline("POST /vn", IOException("down"))
            assertEquals("$start Connect to the internet to load it.", message(offline, hasCopy = false))
            assertEquals("$start Try again later.", message(IllegalStateException(), hasCopy = false))
            assertEquals("This page may be out of date.", message(offline, hasCopy = true))
        }
    }

    @Test
    fun theTwoNames() {
        fun both(
            name: String?,
            original: String?,
        ) = TitlesLanguage.entries.map { namesOf(name, original, it) }
        assertEquals(listOf("Kotomi" to "\u3053\u3068\u307F", "\u3053\u3068\u307F" to "Kotomi"), both("Kotomi", "\u3053\u3068\u307F"))
        for (original in listOf(null, " ", "Kotomi")) {
            assertEquals("$original", List(2) { "Kotomi" to null }, both("Kotomi", original))
        }
        assertEquals(List(2) { null to null }, both(null, null))
    }

    @Test
    fun theTextsOfACharacter() {
        val character =
            character.copy(
                sex = listOf(CharacterSex.Known.Female, CharacterSex.Known.Male),
                gender = listOf(null, CharacterGender.Known.NonBinary),
                birthday = Birthday(month = 5, day = 13),
                bloodType = BloodType.Known.Ab,
                image = image,
            )
        for (choice in listOf(SpoilerChoice.Hide, SpoilerChoice.Minor)) {
            assertEquals("Female", character.sexText(choice)?.inEnglish())
            assertNull(character.genderAt(choice))
        }
        assertEquals("Male", character.sexText(SpoilerChoice.All)?.inEnglish())
        assertEquals(CharacterGender.Known.NonBinary, character.genderAt(SpoilerChoice.All))
        assertEquals(
            "without a real one",
            "Both",
            character.copy(sex = listOf(CharacterSex.Known.Both, null)).sexText(SpoilerChoice.All)?.inEnglish(),
        )
        assertEquals("13 May", character.birthdayText()?.inEnglish())
        assertEquals("Blood type AB", character.bloodTypeText()?.inEnglish())
        assertEquals(PortraitUi("url", isHidden = true, aspectRatio = 0.5f), character.portraitUi(UserPreferences.Default))

        with(this.character) {
            assertNull(sexText(SpoilerChoice.All))
            assertNull(birthdayText())
            assertNull(bloodTypeText())
            assertNull(portraitUi(UserPreferences.Default))
        }
    }

    @Test
    fun theTextsOfARelease() {
        assertNull(release.ageText())
        assertEquals("All ages", release.copy(minage = 0).ageText()?.inEnglish())
        assertEquals("18+", release.copy(minage = 18).ageText()?.inEnglish())

        val marked = release.copy(official = false, patch = true, freeware = true)
        assertEquals(
            listOf("Unofficial", "Partial", "Patch", "Freeware"),
            marked.marks(ReleaseType.Known.Partial).map { it.inEnglish() },
        )
        assertEquals(listOf("Trial"), release.marks(ReleaseType.Known.Trial).map { it.inEnglish() })
        assertEquals(emptyList<UiText>(), release.copy(official = true).marks(ReleaseType.Known.Complete))

        assertEquals(listOf("Key"), release.developerNames(TitlesLanguage.Romanized))
        assertEquals(listOf("Prototype"), release.publisherNames(TitlesLanguage.Romanized))
        assertEquals(listOf("PROTOTYPE"), release.publisherNames(TitlesLanguage.Original))

        assertEquals(listOf("Windows", "abc"), release.platformsUi().map { it.name.inEnglish() })
        val languages = release.languagesUi()
        assertEquals(listOf("Japanese", "English (machine translation)"), languages.map { it.name.inEnglish() })
        assertEquals(
            Language.Known.English
                .toUi()
                .flag,
            languages.last().flag,
        )
    }

    private val image =
        VnImage(
            id = "ch1",
            url = "url",
            thumbnail = null,
            size = ImageSize(width = 100, height = 200),
            thumbnailSize = null,
            sexual = 0.0,
            violence = 2.0,
            votecount = 1,
        )

    private val character =
        VnCharacter(
            id = CharacterId(1),
            name = "Ichinose Kotomi",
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
            traits = emptyList(),
            vns = emptyList(),
        )

    private val release =
        VnRelease(
            id = ReleaseId(1),
            title = "Clannad",
            alttitle = null,
            languages =
                listOf(
                    ReleaseLanguage(Language.Known.Japanese, title = null, latin = null, mtl = false, main = true),
                    ReleaseLanguage(Language.Known.English, title = null, latin = null, mtl = true, main = false),
                ),
            platforms = listOf(Platform.Known.Windows, Platform.of("abc")),
            media = emptyList(),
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
            vns = emptyList(),
            producers =
                listOf(
                    ReleaseProducer("p24", "Key", original = null, developer = true, publisher = false),
                    ReleaseProducer("p25", "Prototype", original = "PROTOTYPE", developer = false, publisher = true),
                ),
            extlinks = emptyList(),
            images = emptyList(),
        )
}
