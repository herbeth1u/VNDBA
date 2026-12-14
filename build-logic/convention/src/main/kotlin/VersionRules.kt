/**
 * `BUILD-7` and `BUILD-8` as pure functions. `versionName` and `versionCode` are literals in `app/build.gradle.kts`
 * because F-Droid reads them with a regular expression, without running Gradle. The two expressions below follow the
 * ones of fdroidserver (`vnsearch_g` and `vcsearch_g`); the rehearsal of gate G2 runs the real tool.
 */
object VersionRules {
    private val versionNameLiteral = Regex("""[Vv]ersionName[ \t]*=?[ \t]*(["'])(.*?)\1""")
    private val versionCodeLiteral = Regex("""[Vv]ersionCode[ \t]*=?[ \t]*([0-9]+)""")
    private val semanticVersion = Regex("""^(\d+)\.(\d+)\.(\d+)$""")
    private val tagName = Regex("""^v(\d+\.\d+\.\d+)$""")
    private val assignment = Regex("""[Vv]ersion(Code|Name)[ \t]*=[^=]|VERSION_(CODE|NAME)\s*=""")

    class Literals(
        val versionName: List<String>,
        val versionCode: List<Int>,
    )

    /** The literals that a line-by-line regular expression finds. Comment lines are skipped. */
    fun literalsIn(buildFileText: String): Literals {
        val lines = buildFileText.lines().filterNot { isComment(it) }
        return Literals(
            versionName = lines.mapNotNull { versionNameLiteral.find(it)?.groupValues?.get(2) },
            versionCode = lines.mapNotNull { versionCodeLiteral.find(it)?.groupValues?.get(1)?.toIntOrNull() },
        )
    }

    /** `versionCode = major * 10000 + minor * 100 + patch` (5.0.0 gives 50000). Minor and patch stay below 100. */
    fun expectedVersionCode(versionName: String): Int {
        val (major, minor, patch) =
            semanticVersion.matchEntire(versionName)?.destructured
                ?: throw IllegalArgumentException("'$versionName' is not of the form major.minor.patch")
        require(minor.toInt() < 100 && patch.toInt() < 100) { "minor and patch must be below 100 in '$versionName'" }
        return major.toInt() * 10_000 + minor.toInt() * 100 + patch.toInt()
    }

    /**
     * What is wrong with the literals of [buildFileText] and the release tag [tag] (empty when nothing is). The tag is
     * `vX.Y.Z`; it must equal `versionName`, and `versionCode` must follow the formula.
     */
    fun check(
        buildFileText: String,
        tag: String,
    ): List<String> {
        val literals = literalsIn(buildFileText)
        val violations = mutableListOf<String>()
        if (literals.versionName.size != 1) {
            violations += "app/build.gradle.kts must hold exactly one versionName literal, found ${literals.versionName.size} (BUILD-7)"
        }
        if (literals.versionCode.size != 1) {
            violations += "app/build.gradle.kts must hold exactly one versionCode literal, found ${literals.versionCode.size} (BUILD-7)"
        }
        val name = literals.versionName.singleOrNull()
        val code = literals.versionCode.singleOrNull()
        val tagVersion = tagName.matchEntire(tag)?.groupValues?.get(1)
        if (tagVersion == null) violations += "The tag '$tag' is not of the form vX.Y.Z (BUILD-8)"
        if (name != null) {
            if (tagVersion != null && tagVersion != name) {
                violations += "The tag '$tag' differs from versionName '$name' (BUILD-8)"
            }
            runCatching { expectedVersionCode(name) }
                .onFailure { violations += "${it.message} (BUILD-7)" }
                .onSuccess { expected ->
                    if (code != null && code != expected) {
                        violations += "versionCode is $code but versionName '$name' gives $expected (BUILD-7)"
                    }
                }
        }
        return violations
    }

    /** BUILD-7 says "and nowhere else": the lines of another build file that assign a version are returned. */
    fun strayAssignments(
        fileName: String,
        text: String,
    ): List<String> =
        text
            .lines()
            .withIndex()
            .filter { (_, line) -> !isComment(line) && assignment.containsMatchIn(line) }
            .map { (index, line) -> "$fileName:${index + 1} assigns a version: ${line.trim()} (BUILD-7)" }

    private fun isComment(line: String): Boolean = line.trim().let { it.startsWith("//") || it.startsWith("*") || it.startsWith("/*") }
}
