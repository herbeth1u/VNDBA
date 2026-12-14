import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionRulesTest {
    private val appBuildFile =
        """
        android {
            defaultConfig {
                applicationId = "org.vndba.app"
                // BUILD-7: literals, and nowhere else. versionCode = major * 10000 + minor * 100 + patch.
                versionCode = 50000
                versionName = "5.0.0"
            }
        }
        """.trimIndent()

    @Test
    fun theFormulaGivesTheDocumentedExamples() {
        assertEquals(50000, VersionRules.expectedVersionCode("5.0.0"))
        assertEquals(50101, VersionRules.expectedVersionCode("5.1.1"))
        assertEquals(51203, VersionRules.expectedVersionCode("5.12.3"))
        assertEquals(120000, VersionRules.expectedVersionCode("12.0.0"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun aVersionWithAQualifierIsRejected() {
        VersionRules.expectedVersionCode("5.0.0-beta")
    }

    @Test(expected = IllegalArgumentException::class)
    fun aMinorAbove99IsRejected() {
        VersionRules.expectedVersionCode("5.100.0")
    }

    @Test
    fun theLiteralsOfTheSkeletonAreFoundByTheRegularExpressions() {
        val literals = VersionRules.literalsIn(appBuildFile)
        assertEquals(listOf("5.0.0"), literals.versionName)
        assertEquals(listOf(50000), literals.versionCode)
    }

    @Test
    fun theTagOfTheSkeletonPasses() {
        assertEquals(emptyList<String>(), VersionRules.check(appBuildFile, "v5.0.0"))
    }

    @Test
    fun aTagThatDiffersFromVersionNameFails() {
        val violation = VersionRules.check(appBuildFile, "v5.0.1").single()
        assertTrue(violation, "differs from versionName" in violation)
    }

    @Test
    fun aTagWithoutTheLeadingVFails() {
        assertTrue(VersionRules.check(appBuildFile, "5.0.0").single().contains("vX.Y.Z"))
    }

    @Test
    fun aVersionCodeThatBreaksTheFormulaFails() {
        val violation = VersionRules.check(appBuildFile.replace("50000", "50001"), "v5.0.0").single()
        assertTrue(violation, "gives 50000" in violation)
    }

    @Test
    fun aVersionNameComputedFromAnotherValueIsNotALiteral() {
        val computed = appBuildFile.replace("versionName = \"5.0.0\"", "versionName = project.property(\"v\").toString()")
        val violations = VersionRules.check(computed, "v5.0.0")
        assertTrue(violations.toString(), violations.any { "exactly one versionName literal" in it })
    }

    @Test
    fun twoLiteralsFail() {
        val twice = appBuildFile + "\nversionName = \"5.0.1\""
        assertTrue(VersionRules.check(twice, "v5.0.0").any { "exactly one versionName literal" in it })
    }

    @Test
    fun anAssignmentInAnotherBuildFileIsFound() {
        val stray = "    defaultConfig {\n        versionName = \"1.0\"\n    }\n// versionCode = 3 in a comment is fine"
        val found = VersionRules.strayAssignments("AndroidApplicationConventionPlugin.kt", stray)
        assertEquals(1, found.size)
        assertTrue(found.single(), ":2 " in found.single())
    }

    @Test
    fun aVersionNameInGradlePropertiesIsFound() {
        assertEquals(1, VersionRules.strayAssignments("gradle.properties", "VERSION_NAME=5.0.0").size)
    }
}
