package org.vndba.app.architecture

/**
 * The guards of the telemetry (lot LT). Like the rules of [ArchitectureRules], each takes the text that it checks as an
 * argument, so that it also runs on a faulty sample (QUAL-7).
 */
object TelemetryGuards {
    /** The two hosts that the app contacts after a consent. */
    private val postHogHosts = listOf("eu.i.posthog.com", "eu-assets.i.posthog.com")

    /** LT-I15: the privacy policy [page] names each host of PostHog. A host inside a longer one does not count. */
    fun missingHosts(page: String): List<String> =
        postHogHosts
            .filterNot { host -> Regex("""(?<![\w.-])${Regex.escape(host)}(?![\w-]|\.\w)""").containsMatchIn(page) }
            .map { "site/privacy/index.html does not name the host '$it' (LT-I15)" }
}
