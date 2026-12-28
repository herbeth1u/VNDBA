/**
 * The rules of `ARCH-STATE-12` and `QUAL-5` over the text of the Compose compiler reports, as pure functions.
 *
 * Measured facts that shape the parser (Kotlin 2.5.0, see docs/architecture/quality-gates.md):
 * - a parameter line starts with `stable` or `unstable` when the compiler knows the answer, and with nothing when it
 *   does not: `List<String>` has no prefix, and neither has a class declared in another file of the same module;
 * - so a line without prefix is resolved against the `*-classes.txt` report of the same module: it passes only when
 *   that report lists the class as `stable`. `List` is not listed there, so it fails;
 * - `ImmutableList<X>` has no prefix either when `X` has none. The list is as stable as its elements, so `X` is
 *   resolved in its place;
 * - the reports are incremental: after an incremental compile the class report lacks the classes of the files that
 *   were not recompiled. A type declared in the module's own sources but absent from the report is therefore
 *   `incomplete`, not a violation: the task turns it into a failure in strict mode (continuous integration).
 */
object ComposeStabilityRules {
    class Result(
        val violations: List<String>,
        val incomplete: List<String>,
    )

    private class Finding(
        val message: String,
        val incomplete: Boolean = false,
    )

    private val functionHeader = Regex("""(^|\s)fun\s""")
    private val parameterLine = Regex("""^(unused\s+)?(stable\s+|unstable\s+)?(\S+):\s+(.*)$""")
    private val classLine = Regex("""^(stable|unstable|runtime)\s+class\s+(\S+)\s*\{""")
    private val declaration = Regex("""\b(?:class|object|interface)\s+(\w+)""")

    /** The simple names of the types declared in some Kotlin source text. */
    fun declaredTypes(sourceText: String): Set<String> =
        declaration.findAll(sourceText).map { it.groupValues[1] }.toSet()

    fun check(
        composables: String,
        classes: String,
        declaredInSources: Set<String> = emptySet(),
    ): Result {
        val classStability = parseClasses(classes)
        val findings = checkComposables(composables, classStability, declaredInSources)
        val violations = findings.filterNot { it.incomplete }.map { it.message } + checkUiStates(classStability)
        return Result(violations.sorted(), findings.filter { it.incomplete }.map { it.message }.sorted())
    }

    /** The stability of each class declared in the module, by fully qualified name. */
    private fun parseClasses(text: String): Map<String, String> =
        text
            .lines()
            .mapNotNull { classLine.find(it.trim())?.groupValues }
            .associate { groups -> groups[2] to groups[1] }

    private fun checkUiStates(classes: Map<String, String>): List<String> =
        classes
            .filter { (name, stability) -> name.endsWith("UiState") && stability != "stable" }
            .map { (name, stability) -> "class $name is reported $stability: a UiState must be stable (ARCH-STATE-12)" }

    private fun checkComposables(
        text: String,
        classes: Map<String, String>,
        declaredInSources: Set<String>,
    ): List<Finding> {
        val findings = mutableListOf<Finding>()
        var function: String? = null
        for (raw in text.lines()) {
            val line = raw.trim()
            val isHeader = functionHeader.containsMatchIn(line) && (line.endsWith("(") || line.endsWith("()"))
            when {
                isHeader -> {
                    val name = line.substringAfter("fun ").substringBefore("(").substringAfterLast('.')
                    val flags = line.substringBefore("fun ")
                    if ("restartable" in flags && "skippable" !in flags) {
                        findings += Finding("$name is restartable but not skippable (QUAL-5)")
                    }
                    function = name.takeUnless { line.endsWith("()") }
                }
                // A composable that returns a value closes its parameters with `): ReturnType`.
                line == ")" || line.startsWith("):") -> function = null
                function != null -> checkParameter(function, line, classes, declaredInSources)?.let { findings += it }
            }
        }
        return findings
    }

    private fun checkParameter(
        function: String,
        line: String,
        classes: Map<String, String>,
        declaredInSources: Set<String>,
    ): Finding? {
        val groups = parameterLine.find(line)?.groupValues ?: return null
        val type = groups[4].substringBefore(" = ")
        val parameter = "${groups[3]}: $type"
        return when (groups[2].trim()) {
            "stable" -> null
            "unstable" -> Finding("$function: parameter '$parameter' is unstable (ARCH-STATE-12)")
            else -> {
                val simple = resolvedType(type)
                val stability = classes.entries.firstOrNull { it.key.substringAfterLast('.') == simple }?.value
                when {
                    stability == "stable" -> null
                    stability == null && simple in declaredInSources ->
                        Finding("$function: '$parameter' is declared here but missing from the class report", true)
                    else -> Finding("$function: parameter '$parameter' has no stable marker in the report (ARCH-STATE-12)")
                }
            }
        }
    }

    /** The simple name of the type that decides: the elements of an `ImmutableList`, or the type itself. */
    private tailrec fun resolvedType(type: String): String {
        val simple = type.substringBefore('<').removeSuffix("?").trim()
        if (simple != "ImmutableList") return simple
        return resolvedType(type.substringAfter('<').substringBeforeLast('>'))
    }
}
