import org.gradle.api.GradleException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** The debug key signs a release build on request only (BUILD-10, REL-3). */
class DebugSignedReleaseRulesTest {
    private fun messageOf(
        property: String,
        isCi: Boolean,
    ): String {
        val failure =
            assertThrows(GradleException::class.java) { signsReleaseWithDebugKey(property, isCi, hasReleaseKey = false) }
        return failure.message.orEmpty()
    }

    @Test
    fun withoutThePropertyTheBuildStaysUnsigned() {
        assertFalse(signsReleaseWithDebugKey(property = null, isCi = false, hasReleaseKey = false))
        assertFalse(signsReleaseWithDebugKey(property = null, isCi = true, hasReleaseKey = false))
    }

    @Test
    fun thePropertyAsksForTheDebugKey() {
        assertTrue(signsReleaseWithDebugKey("true", isCi = false, hasReleaseKey = false))
        assertFalse(signsReleaseWithDebugKey("false", isCi = false, hasReleaseKey = false))
    }

    @Test
    fun theReleaseKeyWins() {
        assertFalse(signsReleaseWithDebugKey("true", isCi = false, hasReleaseKey = true))
    }

    @Test
    fun thePropertyIsRefusedInCi() {
        for (value in listOf("true", "false")) {
            assertEquals("vndba.debugSignedRelease must not be set in CI", messageOf(value, isCi = true))
        }
    }

    @Test
    fun anotherValueIsRefused() {
        for (value in listOf("", "TRUE", "yes")) {
            assertEquals("[$value]", "vndba.debugSignedRelease must be true or false", messageOf(value, isCi = false))
        }
    }
}
