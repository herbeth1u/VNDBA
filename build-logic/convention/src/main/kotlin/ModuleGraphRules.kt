/** One edge of the module graph: the module `from` can see the module `to` (Gradle project paths). */
data class ModuleEdge(
    val from: String,
    val to: String,
    /** How the edge was found: declared by the module, or exposed to it by the `api` of another module. */
    val kind: Kind,
) {
    enum class Kind { DECLARED, EXPOSED }
}

/**
 * The rules of `ARCH-DEP-1` to `ARCH-DEP-5`, `ARCH-DEP-10` and `ARCH-DEP-11` as pure functions, so that they are tested
 * without Gradle. The matrix is the one of docs/architecture/dependency-rules.md. A same-root edge is allowed only for the
 * roots whose row says so, and never for a module towards itself.
 */
object ModuleGraphRules {
    /**
     * The one `:support` module that `:app`, `:feature` and `:domain` may reach, and only through the `api` of another
     * module (ARCH-DEP-10, ADR 0022).
     */
    const val EXPOSED_VOCABULARY_MODULE: String = ":support:vndbmodel"

    /** The modules that hold test code only (ARCH-DEP-11). */
    val TEST_MODULES: Set<String> = setOf(":core:testing", ":core:uitesting", ":support:vndbtesting")

    private val vocabularyRoots = setOf("app", "feature", "domain")

    private val allowedTargets: Map<String, Set<String>> =
        mapOf(
            "app" to setOf("feature", "domain", "data", "core"),
            "feature" to setOf("domain", "data", "core"),
            "domain" to setOf("domain", "data", "core"),
            "data" to setOf("data", "support", "core"),
            "support" to setOf("support", "core"),
            "core" to setOf("core"),
        )

    /** The root of a project path (`:data:vnlist` gives `data`), or null when it is not one of the six roots. */
    fun rootOf(path: String): String? = path.removePrefix(":").substringBefore(':').takeIf { it in allowedTargets }

    /** ARCH-MOD-1: modules live only under the six roots. The root project itself is not a module. */
    fun checkModules(paths: Collection<String>): List<String> =
        paths
            .filter { it != ":" && rootOf(it) == null }
            .sorted()
            .map { "$it is not under one of the roots ${allowedTargets.keys.joinToString { r -> ":$r" }} (ARCH-MOD-1)" }

    fun checkEdges(edges: Collection<ModuleEdge>): List<String> {
        val unique = edges.filter { it.from != it.to }.distinctBy { it.from to it.to }
        return (matrixViolations(unique) + testModuleViolations(unique) + cycleViolations(unique)).sorted()
    }

    private fun matrixViolations(edges: List<ModuleEdge>): List<String> =
        edges.mapNotNull { edge ->
            val fromRoot = rootOf(edge.from)
            val toRoot = rootOf(edge.to)
            if (fromRoot == null || toRoot == null || toRoot in allowedTargets.getValue(fromRoot)) {
                null
            } else if (isExposedVocabulary(edge, fromRoot)) {
                null
            } else {
                "${edge.from} -> ${edge.to} is forbidden: ${explain(fromRoot, toRoot)}${how(edge)}"
            }
        }

    /** The edges come from the production classpaths only, so a `testImplementation` is never one of them. */
    private fun testModuleViolations(edges: List<ModuleEdge>): List<String> =
        edges
            .filter { it.to in TEST_MODULES && it.from !in TEST_MODULES }
            .map {
                "${it.from} -> ${it.to} is forbidden: a module of test code is reached by test classpaths only " +
                    "(ARCH-DEP-11)${how(it)}"
            }

    private fun isExposedVocabulary(
        edge: ModuleEdge,
        fromRoot: String,
    ): Boolean =
        edge.kind == ModuleEdge.Kind.EXPOSED && edge.to == EXPOSED_VOCABULARY_MODULE && fromRoot in vocabularyRoots

    private fun explain(
        fromRoot: String,
        toRoot: String,
    ): String =
        when {
            toRoot == "support" ->
                "only :data and :support modules may depend on :support, and :app, :feature and :domain reach " +
                    "$EXPOSED_VOCABULARY_MODULE only through the api of a :data module (ARCH-DEP-10)"
            fromRoot == "data" && toRoot in setOf("domain", "feature", "app") ->
                ":data never depends on :$toRoot (ARCH-DEP-5)"
            fromRoot == "feature" && toRoot == "feature" -> "features never depend on each other (ARCH-MOD-8)"
            toRoot == "app" -> "nothing depends on :app (ARCH-DEP-1)"
            else -> ":$fromRoot may not depend on :$toRoot (ARCH-DEP-1)"
        }

    private fun how(edge: ModuleEdge): String =
        if (edge.kind == ModuleEdge.Kind.EXPOSED) " (reached through the api of another module)" else ""

    /** ARCH-DEP-2: `:data -> :data` must stay acyclic. The same holds for every other root that allows same-root edges. */
    private fun cycleViolations(edges: List<ModuleEdge>): List<String> =
        edges
            .groupBy { rootOf(it.from) }
            .filterKeys { root -> root != null && root in allowedTargets.getValue(root) }
            .flatMap { (root, rootEdges) ->
                val sameRoot = rootEdges.filter { rootOf(it.to) == root }
                findCycle(sameRoot)?.let { cycle ->
                    listOf("Cycle between :$root modules: ${cycle.joinToString(" -> ")} (ARCH-DEP-2)")
                }.orEmpty()
            }

    /** A depth-first search that returns one cycle, closed on its first module, or null. */
    private fun findCycle(edges: List<ModuleEdge>): List<String>? {
        val next = edges.groupBy({ it.from }, { it.to })
        val done = mutableSetOf<String>()

        fun visit(
            node: String,
            stack: List<String>,
        ): List<String>? {
            if (node in stack) return stack.dropWhile { it != node } + node
            if (!done.add(node)) return null
            return next[node].orEmpty().sorted().firstNotNullOfOrNull { visit(it, stack + node) }
        }
        return next.keys.sorted().firstNotNullOfOrNull { visit(it, emptyList()) }
    }
}
