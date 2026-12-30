package org.vndba.app.architecture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Each guard of [TelemetryGuards] runs on the project, then on samples that it must refuse (QUAL-7). */
class TelemetryGuardsTest {
    // The working directory of a unit test is `app/`.
    private val root = File("..")
    private val privacyPage = File(root, "site/privacy/index.html")
    private val none = emptyList<String>()

    private fun assertMissing(
        page: String,
        vararg hosts: String,
    ) {
        val violations = TelemetryGuards.missingHosts(page)

        assertEquals(violations.joinToString("\n"), hosts.size, violations.size)
        hosts.zip(violations).forEach { (host, violation) -> assertTrue(violation, "'$host'" in violation) }
    }

    @Test
    fun thePrivacyPageNamesTheHostsOfPostHog() {
        assertMissing(privacyPage.readText())
    }

    @Test
    fun hostsAtTheEndOfASentenceAndInAnAddressAreFound() {
        assertMissing("The app contacts https://eu.i.posthog.com/flags and eu-assets.i.posthog.com.")
    }

    @Test
    fun aPageWithOnlyOneHostFails() {
        assertMissing("<code>eu-assets.i.posthog.com</code>", "eu.i.posthog.com")
        assertMissing("<code>eu.i.posthog.com</code>", "eu-assets.i.posthog.com")
    }

    @Test
    fun aPageWithoutAHostFails() {
        assertMissing("", "eu.i.posthog.com", "eu-assets.i.posthog.com")
    }

    @Test
    fun aHostInsideALongerOneDoesNotCount() {
        assertMissing(
            "x.eu.i.posthog.com eu.i.posthog.com.example.org my-eu-assets.i.posthog.com",
            "eu.i.posthog.com",
            "eu-assets.i.posthog.com",
        )
    }

    @Test
    fun theCatalogHasTheTestedVersionOfPostHog() {
        assertEquals(none, TelemetryGuards.catalogViolations(File(root, "gradle/libs.versions.toml").readText()))
    }

    @Test
    fun anotherVersionOrTheAndroidArtifactFails() {
        val good = "# https://github.com/PostHog/posthog-android/releases\nposthog = \"7.4.4\""
        assertEquals(none, TelemetryGuards.catalogViolations(good))

        assertEquals(1, TelemetryGuards.catalogViolations("posthog = \"7.4.5\"").size)
        assertEquals(1, TelemetryGuards.catalogViolations("# posthog = \"7.4.4\"").size)
        val android = "$good\nposthog-android = { module = \"com.posthog:posthog-android\", version.ref = \"posthog\" }"
        assertEquals(1, TelemetryGuards.catalogViolations(android).size)
    }

    private fun sourceFiles(isWanted: (File) -> Boolean): List<File> =
        root
            .walkTopDown()
            .onEnter { it == root || (it.name != "build" && !it.name.startsWith(".")) }
            .filter(isWanted)
            .toList()

    @Test
    fun noRuleOfR8SwitchesTheObfuscationOff() {
        val rules = sourceFiles { it.extension == "pro" }

        assertTrue("No .pro file was found, so the guard looks at nothing", rules.isNotEmpty())
        assertEquals(none, rules.flatMap { TelemetryGuards.obfuscationViolations(it.readText()) })
    }

    @Test
    fun aRuleThatSwitchesTheObfuscationOffFails() {
        assertEquals(1, TelemetryGuards.obfuscationViolations("-keepattributes SourceFile\n  -dontobfuscate # why").size)
        assertEquals(none, TelemetryGuards.obfuscationViolations("# -dontobfuscate is forbidden"))
    }

    @Test
    fun theTokenIsNotReplacedInACommittedFile() {
        assertEquals(none, TelemetryGuards.propertyViolations(File(root, "gradle.properties").readText()))
    }

    @Test
    fun aCommittedTokenPropertyFails() {
        assertEquals(1, TelemetryGuards.propertyViolations("org.gradle.caching=true\nvndba.posthogToken=phc_x").size)
        assertEquals(1, TelemetryGuards.propertyViolations("vndba.debugSignedRelease=true").size)
    }

    @Test
    fun noTextOfTheAppNamesPostHog() {
        val strings = sourceFiles { it.name == "strings.xml" }

        assertTrue("No strings.xml file was found, so the guard looks at nothing", strings.isNotEmpty())
        assertEquals(none, strings.flatMap { TelemetryGuards.nameViolations(it.readText()) })
    }

    @Test
    fun aTextThatNamesPostHogFails() {
        val sample = "<string name=\"a\">Reports go to POSTHOG</string>\n<string name=\"b\">Reports go to a tool</string>"
        assertEquals(1, TelemetryGuards.nameViolations(sample).size)
    }
}
