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

    /**
     * LT-I13, DEPS-8: the version [catalog] has the version that the tests of the module were written against, and never
     * the Android artifact. The comments are ignored: the release notes are in the repository `posthog-android`.
     */
    fun catalogViolations(catalog: String): List<String> {
        val lines = catalog.lines().map { it.substringBefore('#').trim() }
        return listOfNotNull(
            "gradle/libs.versions.toml has no line posthog = \"7.4.4\": replay the tests of :core:logging-posthog (LT-I13)"
                .takeUnless { "posthog = \"7.4.4\"" in lines },
            "gradle/libs.versions.toml names posthog-android (DEPS-8)".takeIf { lines.any { "posthog-android" in it } },
        )
    }

    /** The traces are read with `mapping.txt`, so R8 always obfuscates. [rules] is the text of a `.pro` file. */
    fun obfuscationViolations(rules: String): List<String> =
        rules
            .lines()
            .filter { "-dontobfuscate" in it.substringBefore('#') }
            .map { "a rule of R8 switches the obfuscation off: '${it.trim()}'" }

    /**
     * LT-I14, BUILD-10: the property that replaces the token and the one that signs a release build with the debug key
     * are for one machine, never in the committed [properties].
     */
    fun propertyViolations(properties: String): List<String> =
        listOfNotNull(
            "gradle.properties holds vndba.posthogToken (LT-I14)".takeIf { "vndba.posthogToken" in properties },
            "gradle.properties holds vndba.debugSignedRelease (BUILD-10)"
                .takeIf { "vndba.debugSignedRelease" in properties },
        )

    /** The app says "a crash reporting tool" (owner, Q13 of lot LT). [strings] is the text of a `strings.xml` file. */
    fun nameViolations(strings: String): List<String> =
        strings
            .lines()
            .filter { it.contains("posthog", ignoreCase = true) }
            .map { "a text of the app names PostHog: '${it.trim()}'" }
}
