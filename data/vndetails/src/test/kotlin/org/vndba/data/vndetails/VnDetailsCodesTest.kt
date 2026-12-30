package org.vndba.data.vndetails

import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.data.vndetails.model.BloodType
import org.vndba.data.vndetails.model.CharacterGender
import org.vndba.data.vndetails.model.CharacterRole
import org.vndba.data.vndetails.model.CharacterSex
import org.vndba.data.vndetails.model.DevStatus
import org.vndba.data.vndetails.model.DeveloperType
import org.vndba.data.vndetails.model.Medium
import org.vndba.data.vndetails.model.RelationType
import org.vndba.data.vndetails.model.ReleaseType
import org.vndba.data.vndetails.model.Spoiler
import org.vndba.data.vndetails.model.StaffRole
import org.vndba.data.vndetails.model.TagCategory
import org.vndba.data.vndetails.model.Voicing
import org.vndba.data.vndetails.remote.CharacterDto
import org.vndba.data.vndetails.remote.toModel

class VnDetailsCodesTest {
    private fun <C, T> check(
        of: (C) -> T,
        known: List<T>,
        unknown: Pair<C, T>,
        expected: Map<C, T>,
    ) {
        assertEquals(expected.values.toList(), known)
        for ((code, value) in expected) assertEquals(value, of(code))
        assertEquals(unknown.second, of(unknown.first))
    }

    @Test
    fun everyCodeIsFoundAndAnUnknownOneIsKept() {
        theNumbers()
        theTextsOfTheVisualNovel()
        theTextsOfTheCharacters()
        theTextsOfTheReleases()

        val sex = CharacterDto(id = "c1", name = "N", sex = listOf(null, "b")).toModel().sex
        assertEquals(listOf(null, CharacterSex.Known.Both), sex)
    }

    private fun theNumbers() {
        check(
            DevStatus::of,
            DevStatus.Known.entries,
            9 to DevStatus.Unrecognised(9),
            mapOf(0 to DevStatus.Known.Finished, 1 to DevStatus.Known.InDevelopment, 2 to DevStatus.Known.Cancelled),
        )
        check(
            Voicing::of,
            Voicing.Known.entries,
            9 to Voicing.Unrecognised(9),
            mapOf(
                1 to Voicing.Known.NotVoiced,
                2 to Voicing.Known.EroScenesOnly,
                3 to Voicing.Known.PartiallyVoiced,
                4 to Voicing.Known.FullyVoiced,
            ),
        )
        check(
            Spoiler::of,
            Spoiler.Known.entries,
            9 to Spoiler.Unrecognised(9),
            mapOf(0 to Spoiler.Known.None, 1 to Spoiler.Known.Minor, 2 to Spoiler.Known.Major),
        )
    }

    private fun theTextsOfTheVisualNovel() {
        check(
            RelationType::of,
            RelationType.Known.entries,
            "zzz" to RelationType.Unrecognised("zzz"),
            mapOf(
                "seq" to RelationType.Known.Sequel,
                "preq" to RelationType.Known.Prequel,
                "set" to RelationType.Known.SameSetting,
                "char" to RelationType.Known.SharesCharacters,
                "side" to RelationType.Known.SideStory,
            ),
        )
        check(
            StaffRole::of,
            StaffRole.Known.entries,
            "zzz" to StaffRole.Unrecognised("zzz"),
            mapOf(
                "scenario" to StaffRole.Known.Scenario,
                "director" to StaffRole.Known.Director,
                "chardesign" to StaffRole.Known.CharacterDesign,
                "art" to StaffRole.Known.Artist,
                "music" to StaffRole.Known.Composer,
                "songs" to StaffRole.Known.Vocals,
                "translator" to StaffRole.Known.Translator,
                "editor" to StaffRole.Known.Editor,
                "qa" to StaffRole.Known.QualityAssurance,
                "staff" to StaffRole.Known.Staff,
            ),
        )
        check(
            DeveloperType::of,
            DeveloperType.Known.entries,
            "zzz" to DeveloperType.Unrecognised("zzz"),
            mapOf(
                "co" to DeveloperType.Known.Company,
                "in" to DeveloperType.Known.Individual,
                "ng" to DeveloperType.Known.AmateurGroup,
            ),
        )
        check(
            TagCategory::of,
            TagCategory.Known.entries,
            "zzz" to TagCategory.Unrecognised("zzz"),
            mapOf(
                "cont" to TagCategory.Known.Content,
                "ero" to TagCategory.Known.Sexual,
                "tech" to TagCategory.Known.Technical,
            ),
        )
    }

    private fun theTextsOfTheCharacters() {
        check(
            CharacterRole::of,
            CharacterRole.Known.entries,
            "zzz" to CharacterRole.Unrecognised("zzz"),
            mapOf(
                "main" to CharacterRole.Known.Protagonist,
                "primary" to CharacterRole.Known.Main,
                "side" to CharacterRole.Known.Side,
                "appears" to CharacterRole.Known.Appears,
            ),
        )
        check(
            CharacterSex::of,
            CharacterSex.Known.entries,
            "zzz" to CharacterSex.Unrecognised("zzz"),
            mapOf(
                "m" to CharacterSex.Known.Male,
                "f" to CharacterSex.Known.Female,
                "b" to CharacterSex.Known.Both,
                "n" to CharacterSex.Known.Sexless,
            ),
        )
        check(
            CharacterGender::of,
            CharacterGender.Known.entries,
            "zzz" to CharacterGender.Unrecognised("zzz"),
            mapOf(
                "m" to CharacterGender.Known.Male,
                "f" to CharacterGender.Known.Female,
                "o" to CharacterGender.Known.NonBinary,
                "a" to CharacterGender.Known.Ambiguous,
            ),
        )
        check(
            BloodType::of,
            BloodType.Known.entries,
            "zzz" to BloodType.Unrecognised("zzz"),
            mapOf(
                "a" to BloodType.Known.A,
                "b" to BloodType.Known.B,
                "ab" to BloodType.Known.Ab,
                "o" to BloodType.Known.O,
            ),
        )
    }

    private fun theTextsOfTheReleases() {
        check(
            Medium::of,
            Medium.Known.entries,
            "zzz" to Medium.Unrecognised("zzz"),
            mapOf(
                "blr" to Medium.Known.BluRay,
                "mrt" to Medium.Known.Cartridge,
                "cas" to Medium.Known.CassetteTape,
                "cd" to Medium.Known.Cd,
                "dc" to Medium.Known.DownloadCard,
                "dvd" to Medium.Known.Dvd,
                "flp" to Medium.Known.Floppy,
                "gdr" to Medium.Known.GdRom,
                "in" to Medium.Known.InternetDownload,
                "mem" to Medium.Known.MemoryCard,
                "nod" to Medium.Known.NintendoOpticalDisc,
                "umd" to Medium.Known.Umd,
                "otc" to Medium.Known.Other,
            ),
        )
        check(
            ReleaseType::of,
            ReleaseType.Known.entries,
            "zzz" to ReleaseType.Unrecognised("zzz"),
            mapOf(
                "trial" to ReleaseType.Known.Trial,
                "partial" to ReleaseType.Known.Partial,
                "complete" to ReleaseType.Known.Complete,
            ),
        )
    }
}
