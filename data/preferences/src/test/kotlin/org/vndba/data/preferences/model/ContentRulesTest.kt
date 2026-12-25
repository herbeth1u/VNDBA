package org.vndba.data.preferences.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentRulesTest {
    @Test
    fun theBoundsOfTheTwoScores() {
        val levels =
            listOf(
                listOf(-1.0, 0.0, 0.4) to 0,
                listOf(0.41, 1.3) to 1,
                listOf(1.31, 2.0, null, Double.NaN) to 2,
            )

        levels.forEach { (scores, index) ->
            scores.forEach { score ->
                assertEquals("sexual $score", SexualLevel.entries[index], sexualLevelOf(score))
                assertEquals("violence $score", ViolenceLevel.entries[index], violenceLevelOf(score))
            }
        }
        assertEquals(listOf(SexualLevel.Safe, SexualLevel.Suggestive, SexualLevel.Explicit), SexualLevel.entries.toList())
        assertEquals(listOf(ViolenceLevel.Safe, ViolenceLevel.Violent, ViolenceLevel.Brutal), ViolenceLevel.entries.toList())
    }

    @Test
    fun anImageIsBlurredAboveEitherLevel() {
        val scores = listOf(0.0, 1.0, 2.0)
        val pairs = (0..2).flatMap { sexual -> (0..2).map { violence -> sexual to violence } }
        assertEquals(9, pairs.size)

        pairs.forEach { (chosenSexual, chosenViolence) ->
            val preferences =
                UserPreferences.Default.copy(
                    sexualLevel = SexualLevel.entries[chosenSexual],
                    violenceLevel = ViolenceLevel.entries[chosenViolence],
                )
            pairs.forEach { (sexual, violence) ->
                assertEquals(
                    "chosen $chosenSexual and $chosenViolence, image $sexual and $violence",
                    sexual > chosenSexual || violence > chosenViolence,
                    preferences.blursImage(scores[sexual], scores[violence]),
                )
            }
        }

        assertTrue("an image without scores", UserPreferences.Default.blursImage(sexual = null, violence = null))
        val everything =
            UserPreferences.Default.copy(sexualLevel = SexualLevel.Explicit, violenceLevel = ViolenceLevel.Brutal)
        assertFalse("everything is shown", everything.blursImage(sexual = null, violence = null))
    }

    @Test
    fun theSpoilerLevelOfAVisualNovel() {
        assertEquals(listOf(0, 1, 2), listOf(SpoilerLevel.Hide, SpoilerLevel.Minor, SpoilerLevel.All).map { it.value })

        SpoilerLevel.entries.forEach { level ->
            val off = UserPreferences.Default.copy(spoilerLevel = level, spoilIfFinished = false)
            val on = off.copy(spoilIfFinished = true)

            assertEquals(level, off.spoilerLevelFor(isFinished = false))
            assertEquals(level, off.spoilerLevelFor(isFinished = true))
            assertEquals(level, on.spoilerLevelFor(isFinished = false))
            assertEquals(SpoilerLevel.All, on.spoilerLevelFor(isFinished = true))
        }
    }
}
