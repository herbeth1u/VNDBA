import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The signing configuration exists only when every variable is present (REL-3). These tests use fake values that are
 * not secrets; they check the decision, never a real keystore.
 */
class ReleaseSigningRulesTest {
    private val complete =
        mapOf(
            "RELEASE_KEYSTORE_PATH" to "/tmp/release.keystore",
            "RELEASE_KEYSTORE_PASSWORD" to "store-pass",
            "RELEASE_KEY_ALIAS" to "my-key",
            "RELEASE_KEY_PASSWORD" to "key-pass",
        )

    @Test
    fun everyVariableGivesACompleteConfiguration() {
        val result = ReleaseSigningRules.resolve(complete::get)
        val signing = (result as ReleaseSigningResult.Complete).signing
        assertEquals(ReleaseSigning("/tmp/release.keystore", "store-pass", "my-key", "key-pass"), signing)
    }

    @Test
    fun noVariableMeansAnOrdinaryUnsignedBuild() {
        assertEquals(ReleaseSigningResult.Absent, ReleaseSigningRules.resolve { null })
    }

    @Test
    fun eachMissingVariableLeavesTheConfigurationOut() {
        ReleaseSigning.variableNames.forEach { name ->
            val result = ReleaseSigningRules.resolve((complete - name)::get)
            assertEquals(name, ReleaseSigningResult.Incomplete(listOf(name)), result)
        }
    }

    @Test
    fun aBlankValueCountsAsMissing() {
        val result = ReleaseSigningRules.resolve((complete + ("RELEASE_KEY_ALIAS" to "  "))::get)
        assertEquals(ReleaseSigningResult.Incomplete(listOf("RELEASE_KEY_ALIAS")), result)
    }

    @Test
    fun theIncompleteResultNamesTheVariablesAndNeverTheValues() {
        val result = ReleaseSigningRules.resolve((complete - "RELEASE_KEY_PASSWORD")::get)
        assertFalse(result.toString().contains("store-pass"))
        assertTrue(result.toString().contains("RELEASE_KEY_PASSWORD"))
    }

    @Test
    fun aCompleteConfigurationNeverPrintsItsPasswords() {
        val text = ReleaseSigningRules.resolve(complete::get).toString()
        listOf("store-pass", "key-pass", "my-key").forEach { assertFalse(it, text.contains(it)) }
    }

    @Test
    fun theVariableNamesAreTheOnesOfTheReleaseDocument() {
        assertEquals(
            listOf(
                "RELEASE_KEYSTORE_PATH",
                "RELEASE_KEYSTORE_PASSWORD",
                "RELEASE_KEY_ALIAS",
                "RELEASE_KEY_PASSWORD",
            ),
            ReleaseSigning.variableNames,
        )
    }
}
