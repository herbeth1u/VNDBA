import org.gradle.api.GradleException

/** The Gradle property that signs a local release build with the debug key, so that it can be installed (BUILD-10). */
const val DEBUG_SIGNED_RELEASE_PROPERTY: String = "vndba.debugSignedRelease"

/**
 * True when the release build is signed with the debug key: [property] is "true" and the release key is absent, because
 * the release key always wins. Without the property the APK stays unsigned, which F-Droid needs. Throws a
 * [GradleException] when the property is set in CI, or is neither "true" nor "false".
 */
fun signsReleaseWithDebugKey(
    property: String?,
    isCi: Boolean,
    hasReleaseKey: Boolean,
): Boolean =
    when {
        property == null -> false
        isCi -> throw GradleException("$DEBUG_SIGNED_RELEASE_PROPERTY must not be set in CI")
        property != "true" && property != "false" ->
            throw GradleException("$DEBUG_SIGNED_RELEASE_PROPERTY must be true or false")
        else -> property == "true" && !hasReleaseKey
    }
