import org.gradle.api.GradleException

/** The Gradle property that replaces the production token in a local build. */
const val POSTHOG_TOKEN_PROPERTY: String = "vndba.posthogToken"

private val projectToken = Regex("phc_[A-Za-z0-9]{20,}")

/**
 * The token to compile. Throws a [GradleException] when [override] is set in CI or is not a project token. The message
 * never holds the value: a personal key can be given by mistake.
 */
fun resolvePostHogToken(
    production: String,
    override: String?,
    isCi: Boolean,
): String =
    when {
        override == null -> production
        isCi -> throw GradleException("$POSTHOG_TOKEN_PROPERTY must not be set in CI")
        !projectToken.matches(override) -> throw GradleException("$POSTHOG_TOKEN_PROPERTY is not a PostHog project token")
        else -> override
    }
