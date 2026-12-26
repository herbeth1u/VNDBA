package org.vndba.app.architecture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Each guard of [TelemetryGuards] runs on the project, then on samples that it must refuse (QUAL-7). */
class TelemetryGuardsTest {
    // The working directory of a unit test is `app/`.
    private val privacyPage = File("../site/privacy/index.html")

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
}
