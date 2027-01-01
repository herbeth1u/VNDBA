package org.vndba.domain.vnformatting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.ViolenceLevel
import org.vndba.domain.designsystem.page.PageOptionsUi
import org.vndba.domain.designsystem.page.SexualChoice
import org.vndba.domain.designsystem.page.SpoilerChoice
import org.vndba.domain.designsystem.page.ViolenceChoice
import org.vndba.support.vndbmodel.Spoiler

class PageOptionsTest {
    @Test
    fun theLineOfWhatIsHidden() {
        for ((areTraits, one, many) in listOf(Triple(false, "tag", "tags"), Triple(true, "trait", "traits"))) {
            fun line(
                spoilers: Int,
                sexual: Int,
                hasSpoilers: Boolean = true,
                hasSexual: Boolean = true,
            ) = hiddenLineUi(spoilers, sexual, hasSpoilers, hasSexual, areTraits)?.let { it.text.inEnglish() to it.areAllShown }

            assertEquals("1 spoiler hidden" to false, line(1, 0))
            assertEquals("2 spoilers hidden" to false, line(2, 0))
            assertEquals("1,234 spoilers hidden" to false, line(1_234, 0))
            assertEquals("1 sexual $one hidden" to false, line(0, 1))
            assertEquals("2 sexual $many hidden" to false, line(0, 2))
            assertEquals("1 spoiler and 1 sexual $one hidden" to false, line(1, 1))
            assertEquals("2 spoilers and 1 sexual $one hidden" to false, line(2, 1))
            assertEquals("1 spoiler and 2 sexual $many hidden" to false, line(1, 2))
            assertEquals("2 spoilers and 2 sexual $many hidden" to false, line(2, 2))
            assertEquals("Spoilers shown" to true, line(0, 0, hasSexual = false))
            assertEquals("Sexual $many shown" to true, line(0, 0, hasSpoilers = false))
            assertEquals("Spoilers and sexual $many shown" to true, line(0, 0))
            assertNull(line(0, 0, hasSpoilers = false, hasSexual = false))
        }
    }

    @Test
    fun theLevelsOfAPage() {
        val preferences =
            UserPreferences.Default.copy(
                spoilerLevel = SpoilerLevel.Minor,
                spoilIfFinished = true,
                sexualLevel = SexualLevel.Suggestive,
                violenceLevel = ViolenceLevel.Brutal,
            )
        val options = PageOptionsUi(SpoilerChoice.Minor, SexualChoice.Suggestive, ViolenceChoice.Brutal)
        assertEquals(options, pageOptionsUi(preferences, isFinished = false))
        assertEquals(options.copy(spoilers = SpoilerChoice.All), pageOptionsUi(preferences, isFinished = true))

        // Every level, in both directions: `with` copies the two image levels and nothing else.
        for ((index, spoiler) in SpoilerLevel.entries.withIndex()) {
            val levels =
                preferences.copy(
                    spoilerLevel = spoiler,
                    sexualLevel = SexualLevel.entries[index],
                    violenceLevel = ViolenceLevel.entries[index],
                )
            val page = PageOptionsUi(SpoilerChoice.entries[index], SexualChoice.entries[index], ViolenceChoice.entries[index])
            assertEquals(page, pageOptionsUi(levels, isFinished = false))
            assertEquals(levels.copy(spoilerLevel = SpoilerLevel.Minor), preferences.with(page))
        }

        val shownAt =
            mapOf(
                null to SpoilerChoice.entries,
                0 to SpoilerChoice.entries,
                1 to listOf(SpoilerChoice.Minor, SpoilerChoice.All),
                2 to listOf(SpoilerChoice.All),
                3 to listOf(SpoilerChoice.All),
            )
        for ((code, choices) in shownAt) {
            assertEquals("spoiler $code", choices, SpoilerChoice.entries.filter { code?.let(Spoiler::of).isShown(it) })
        }
    }
}
