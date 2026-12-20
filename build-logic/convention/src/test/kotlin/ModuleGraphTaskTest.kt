import java.io.File
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Architecture test 1 and gate G5: `checkModuleGraph` passes on a good project and fails on each faulty project
 * (a forbidden edge declared directly, hidden behind a helper, reached through an `api`, a `:data` cycle,
 * `:data -> :domain`, a `:feature` using a `:support`).
 */
class ModuleGraphTaskTest {
    @get:Rule
    val folder = TemporaryFolder()

    /** Every module is a `java-library`. [dependencies] maps a module path to the body of its `dependencies` block. */
    private fun project(
        dependencies: Map<String, String>,
        extraModules: List<String> = emptyList(),
    ): File {
        val root = folder.newFolder()
        val modules = (dependencies.keys + extraModules).toSortedSet()
        File(root, "settings.gradle.kts").writeText(
            "rootProject.name = \"sample\"\n" + modules.joinToString("\n") { "include(\"$it\")" } + "\n",
        )
        File(root, "build.gradle.kts").writeText("plugins { id(\"vndba.module.graph\") }\n")
        modules.forEach { path ->
            val dir = File(root, path.removePrefix(":").replace(':', '/')).apply { mkdirs() }
            File(dir, "build.gradle.kts").writeText(
                "plugins { `java-library` }\ndependencies {\n${dependencies[path].orEmpty()}\n}\n",
            )
        }
        return root
    }

    private fun run(
        root: File,
        vararg arguments: String,
    ): GradleRunner =
        GradleRunner
            .create()
            .withProjectDir(root)
            .withPluginClasspath()
            .withArguments("checkModuleGraph", "--stacktrace", *arguments)

    private fun assertFails(
        root: File,
        vararg expected: String,
    ) {
        val result: BuildResult = run(root).buildAndFail()
        expected.forEach { assertTrue("Missing '$it' in:\n${result.output}", it in result.output) }
    }

    @Test
    fun aValidGraphPasses() {
        val root =
            project(
                mapOf(
                    ":app" to "implementation(project(\":feature:a\"))\nimplementation(project(\":data:a\"))",
                    ":feature:a" to "implementation(project(\":data:a\"))\nimplementation(project(\":core:c\"))",
                    ":data:a" to "implementation(project(\":data:b\"))\nimplementation(project(\":support:s\"))",
                    ":data:b" to "api(project(\":core:c\"))",
                    ":support:s" to "implementation(project(\":core:c\"))",
                ),
                extraModules = listOf(":core:c"),
            )
        val result = run(root).build()
        assertTrue(result.output, "BUILD SUCCESSFUL" in result.output)
    }

    @Test
    fun theTaskIsConfigurationCacheSafe() {
        val root =
            project(
                mapOf(":feature:a" to "implementation(project(\":data:a\"))"),
                extraModules = listOf(":data:a"),
            )
        run(root, "--configuration-cache").build()
        val second = run(root, "--configuration-cache").build()
        assertTrue(second.output, "Reusing configuration cache" in second.output)
    }

    @Test
    fun aForbiddenEdgeDeclaredDirectlyFails() {
        val root =
            project(
                mapOf(":feature:a" to "implementation(project(\":feature:b\"))"),
                extraModules = listOf(":feature:b"),
            )
        assertFails(root, ":feature:a -> :feature:b is forbidden", "ARCH-MOD-8")
    }

    @Test
    fun aForbiddenEdgeHiddenBehindAHelperFails() {
        // No `project(":support:s")` literal appears in the build file of the module: a text scan cannot see it.
        val body =
            """
            fun DependencyHandler.addAll(vararg names: String) = names.forEach { add("implementation", project(it)) }
            addAll(listOf("", "support", "s").joinToString(":"))
            """.trimIndent()
        val root = project(mapOf(":feature:a" to body), extraModules = listOf(":support:s"))
        assertFails(root, ":feature:a -> :support:s is forbidden", "ARCH-DEP-10")
    }

    @Test
    fun aForbiddenEdgeReachedThroughAnApiFails() {
        val root =
            project(
                mapOf(
                    ":feature:a" to "implementation(project(\":data:b\"))",
                    ":data:b" to "api(project(\":support:s\"))",
                ),
                extraModules = listOf(":support:s"),
            )
        assertFails(root, ":feature:a -> :support:s is forbidden", "through the api of another module")
    }

    @Test
    fun anImplementationDependencyIsNotExposedToTheModulesAbove() {
        val root =
            project(
                mapOf(
                    ":feature:a" to "implementation(project(\":data:b\"))",
                    ":data:b" to "implementation(project(\":support:s\"))",
                ),
                extraModules = listOf(":support:s"),
            )
        val result = run(root).build()
        assertTrue(result.output, "BUILD SUCCESSFUL" in result.output)
    }

    @Test
    fun aCycleBetweenDataModulesFails() {
        val root =
            project(
                mapOf(
                    ":data:a" to "implementation(project(\":data:b\"))",
                    ":data:b" to "implementation(project(\":data:a\"))",
                ),
            )
        assertFails(root, "Cycle between :data modules", "ARCH-DEP-2")
    }

    @Test
    fun aDataModuleUsingADomainModuleFails() {
        val root =
            project(
                mapOf(":data:a" to "implementation(project(\":domain:d\"))"),
                extraModules = listOf(":domain:d"),
            )
        assertFails(root, ":data:a -> :domain:d is forbidden", "ARCH-DEP-5")
    }

    @Test
    fun aFeatureUsingASupportModuleFails() {
        val root =
            project(
                mapOf(":feature:a" to "implementation(project(\":support:s\"))"),
                extraModules = listOf(":support:s"),
            )
        assertFails(root, ":feature:a -> :support:s is forbidden", "ARCH-DEP-10")
    }

    @Test
    fun featureReachingTheVocabularyModuleThroughDataApiPasses() {
        val root =
            project(
                mapOf(
                    ":feature:a" to "implementation(project(\":data:b\"))",
                    ":data:b" to "api(project(\":support:vndbmodel\"))",
                ),
                extraModules = listOf(":support:vndbmodel"),
            )
        val result = run(root).build()
        assertTrue(result.output, "BUILD SUCCESSFUL" in result.output)
        assertTrue(
            "exposed edge",
            ":feature:a EXPOSED :support:vndbmodel" in File(root, "feature/a/build/module-graph/edges.txt").readText(),
        )
    }

    @Test
    fun featureReachingTheVocabularyModuleThroughDataImplementationHasNoEdge() {
        val root =
            project(
                mapOf(
                    ":feature:a" to "implementation(project(\":data:b\"))",
                    ":data:b" to "implementation(project(\":support:vndbmodel\"))",
                ),
                extraModules = listOf(":support:vndbmodel"),
            )
        val result = run(root).build()
        assertTrue(result.output, "BUILD SUCCESSFUL" in result.output)
        assertTrue(
            "no edge to the vocabulary module",
            ":support:vndbmodel" !in File(root, "feature/a/build/module-graph/edges.txt").readText(),
        )
    }

    @Test
    fun featureDeclaringTheVocabularyModuleFails() {
        val root =
            project(
                mapOf(":feature:a" to "implementation(project(\":support:vndbmodel\"))"),
                extraModules = listOf(":support:vndbmodel"),
            )
        assertFails(root, ":feature:a -> :support:vndbmodel is forbidden", "ARCH-DEP-10")
    }

    @Test
    fun aModuleOutsideTheRootsFails() {
        val root = project(emptyMap(), extraModules = listOf(":misc:x"))
        assertFails(root, ":misc:x is not under one of the roots")
    }

    @Test
    fun theGoodProjectReportIsEmpty() {
        val root = project(mapOf(":app" to "implementation(project(\":core:c\"))"), extraModules = listOf(":core:c"))
        run(root).build()
        assertEquals("", File(root, "build/module-graph/report.txt").readText())
    }
}
