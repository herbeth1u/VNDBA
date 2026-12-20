import java.io.File
import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * `L2-I13`: the task `test` never runs a `*ContractTest`, and `check` never runs `contractTest`. The sample project
 * applies `vndba.contract.test`, the plugin that `vndba.jvm.library` applies, and has one `FooTest` and one
 * `FooContractTest`. `vndba.jvm.library` itself is not applied: it applies the Kotlin, Spotless and Detekt plugins by
 * id, and a TestKit build cannot give it the classes of these plugins (errata E3).
 */
class ContractTestTaskTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun project(): File {
        val root = folder.newFolder()
        File(root, "settings.gradle.kts").writeText("rootProject.name = \"sample\"\n")
        File(root, "build.gradle.kts").writeText(
            """
            plugins { id("vndba.contract.test") }
            repositories { mavenCentral() }
            dependencies { testImplementation("junit:junit:4.13.2") }
            """.trimIndent(),
        )
        val tests = File(root, "src/test/java").apply { mkdirs() }
        File(tests, "FooTest.java").writeText(
            "public class FooTest { @org.junit.Test public void passes() {} }\n",
        )
        File(tests, "FooContractTest.java").writeText(
            "public class FooContractTest { @org.junit.Test public void passes() {} }\n",
        )
        return root
    }

    private fun runner(
        root: File,
        vararg arguments: String,
    ) = GradleRunner
        .create()
        .withProjectDir(root)
        .withPluginClasspath()
        .withArguments(*arguments, "--stacktrace")

    private fun File.testClassesReported(task: String): Set<String> =
        File(this, "build/test-results/$task")
            .listFiles { file -> file.name.startsWith("TEST-") && file.extension == "xml" }
            .orEmpty()
            .map { it.name.removePrefix("TEST-").removeSuffix(".xml") }
            .toSet()

    @Test
    fun testRunsNoContractTest() {
        val root = project()
        runner(root, "test").build()
        assertEquals(setOf("FooTest"), root.testClassesReported("test"))
    }

    @Test
    fun contractTestRunsOnlyContractTests() {
        val root = project()
        runner(root, "contractTest").build()
        assertEquals(setOf("FooContractTest"), root.testClassesReported("contractTest"))
    }

    @Test
    fun checkDoesNotRunContractTest() {
        val root = project()
        val plan = runner(root, "check", "--dry-run").build().output
        assertTrue(plan, ":test SKIPPED" in plan)
        assertFalse(plan, "contractTest" in plan)
    }

    @Test
    fun contractTestIsInTheVerificationGroup() {
        val root = project()
        val output = runner(root, "tasks", "--group", "verification").build().output
        assertTrue(output, "contractTest -" in output)
    }
}
