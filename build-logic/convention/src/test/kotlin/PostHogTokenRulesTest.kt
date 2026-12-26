import org.gradle.api.GradleException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

/** `LT-I14`: a published build holds the production token. The tokens are made up. */
class PostHogTokenRulesTest {
    private val production = "phc_production0000000000"
    private val test = "phc_" + "a1B2".repeat(5)

    private fun messageOf(
        override: String,
        isCi: Boolean,
    ): String {
        val failure = assertThrows(GradleException::class.java) { resolvePostHogToken(production, override, isCi) }
        return failure.message.orEmpty()
    }

    @Test
    fun withoutThePropertyTheTokenIsTheProductionOne() {
        assertEquals(production, resolvePostHogToken(production, override = null, isCi = true))
        assertEquals(production, resolvePostHogToken(production, override = null, isCi = false))
    }

    @Test
    fun aLocalBuildCanUseAnotherProject() {
        assertEquals(test, resolvePostHogToken(production, test, isCi = false))
    }

    @Test
    fun thePropertyIsRefusedInCi() {
        val message = messageOf(test, isCi = true)

        assertEquals("vndba.posthogToken must not be set in CI", message)
    }

    @Test
    fun whatIsNotAProjectTokenIsRefusedWithoutItsValue() {
        val personalKey = "phx_" + "a1B2".repeat(5)
        for (value in listOf("", test.dropLast(1), personalKey, "$test ", "$test-")) {
            val message = messageOf(value, isCi = false)

            assertEquals("[$value]", "vndba.posthogToken is not a PostHog project token", message)
            assertFalse("the message holds the value", value.isNotEmpty() && value in message)
        }
    }
}
