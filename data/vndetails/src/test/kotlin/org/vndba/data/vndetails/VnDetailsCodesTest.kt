package org.vndba.data.vndetails

import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.data.vndetails.model.DevStatus
import org.vndba.data.vndetails.model.DeveloperType
import org.vndba.data.vndetails.model.RelationType
import org.vndba.data.vndetails.model.StaffRole
import org.vndba.data.vndetails.model.TagCategory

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
    }

    private fun theNumbers() {
        check(
            DevStatus::of,
            DevStatus.Known.entries,
            9 to DevStatus.Unrecognised(9),
            mapOf(0 to DevStatus.Known.Finished, 1 to DevStatus.Known.InDevelopment, 2 to DevStatus.Known.Cancelled),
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
                "alt" to RelationType.Known.Alternative,
                "char" to RelationType.Known.SharesCharacters,
                "side" to RelationType.Known.SideStory,
                "par" to RelationType.Known.ParentStory,
                "ser" to RelationType.Known.SameSeries,
                "fan" to RelationType.Known.Fandisc,
                "orig" to RelationType.Known.OriginalGame,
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
}
