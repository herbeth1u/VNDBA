/**
 * The signing configuration of the release build, read from environment variables (REL-3, BUILD-10).
 *
 * The `release` workflow decodes the keystore from the secret `RELEASE_KEYSTORE_BASE64` under `RUNNER_TEMP`, exports
 * its path as `RELEASE_KEYSTORE_PATH`, and gives the other three variables to the Gradle step only. The signing
 * configuration exists only when all four values are present and not blank. Without them the release APK stays
 * unsigned, which is what a pull request and the F-Droid build must produce. A local build can ask for the debug key
 * (`DebugSignedReleaseRules.kt`).
 */
internal data class ReleaseSigning(
    val keystorePath: String,
    val storePassword: String,
    val keyAlias: String,
    val keyPassword: String,
) {
    // A data class prints its properties: keep the passwords out of any log or failure message (SEC-2).
    override fun toString() = "ReleaseSigning(keystorePath=$keystorePath, secrets hidden)"

    companion object {
        const val KEYSTORE_PATH = "RELEASE_KEYSTORE_PATH"
        const val STORE_PASSWORD = "RELEASE_KEYSTORE_PASSWORD"
        const val KEY_ALIAS = "RELEASE_KEY_ALIAS"
        const val KEY_PASSWORD = "RELEASE_KEY_PASSWORD"

        /** The variables that the signing configuration reads, in the order of the declaration above. */
        val variableNames = listOf(KEYSTORE_PATH, STORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD)
    }
}

/** The outcome of reading the environment: a complete configuration, nothing at all, or an incomplete set. */
internal sealed interface ReleaseSigningResult {
    data class Complete(
        val signing: ReleaseSigning,
    ) : ReleaseSigningResult

    /** No variable is set: an ordinary unsigned build. */
    data object Absent : ReleaseSigningResult

    /** Some variables are set and some are not. The build stays unsigned, and the names (never the values) are listed. */
    data class Incomplete(
        val missing: List<String>,
    ) : ReleaseSigningResult
}

internal object ReleaseSigningRules {
    /** [environment] gives the value of a variable, or null when it is not set. */
    fun resolve(environment: (String) -> String?): ReleaseSigningResult {
        val values = ReleaseSigning.variableNames.associateWith { environment(it)?.takeIf { value -> value.isNotBlank() } }
        val missing = values.filterValues { it == null }.keys.toList()
        return when {
            missing.isEmpty() ->
                ReleaseSigningResult.Complete(
                    ReleaseSigning(
                        keystorePath = values.getValue(ReleaseSigning.KEYSTORE_PATH)!!,
                        storePassword = values.getValue(ReleaseSigning.STORE_PASSWORD)!!,
                        keyAlias = values.getValue(ReleaseSigning.KEY_ALIAS)!!,
                        keyPassword = values.getValue(ReleaseSigning.KEY_PASSWORD)!!,
                    ),
                )
            missing.size == values.size -> ReleaseSigningResult.Absent
            else -> ReleaseSigningResult.Incomplete(missing)
        }
    }
}
