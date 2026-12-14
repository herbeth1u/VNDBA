import java.io.File
import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Architecture guard `checkComposeStability` (QUAL-5, QUAL-6, gate G5). The Kotlin compiler is not involved: the
 * sample projects hold report files in the format that the Compose compiler writes.
 */
class ComposeStabilityTaskTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val cleanComposables =
        """
        restartable skippable scheme("[androidx.compose.ui.UiComposable]") fun sample.Screen(
          stable title: String
        )
        """.trimIndent()

    private fun project(
        composables: String? = cleanComposables,
        classes: String = "",
        withComposableSource: Boolean = true,
        testReport: String? = null,
    ): File {
        val root = folder.newFolder()
        File(root, "settings.gradle.kts").writeText("rootProject.name = \"sample\"\n")
        File(root, "build.gradle.kts").writeText("plugins { id(\"vndba.compose.stability.check\") }\n")
        File(root, "src/main/kotlin").mkdirs()
        File(root, "src/main/kotlin/Screen.kt").writeText(
            if (withComposableSource) "@Composable fun Screen(title: String) {}\n" else "fun plain() {}\n",
        )
        if (composables != null) {
            val reports = File(root, "build/compose_reports/compileDebugKotlin").apply { mkdirs() }
            File(reports, "sample-composables.txt").writeText(composables)
            File(reports, "sample-classes.txt").writeText(classes)
        }
        if (testReport != null) {
            val reports = File(root, "build/compose_reports/compileDebugUnitTestKotlin").apply { mkdirs() }
            File(reports, "sample-composables.txt").writeText(testReport)
        }
        return root
    }

    private fun runner(
        root: File,
        vararg arguments: String,
    ) = GradleRunner
        .create()
        .withProjectDir(root)
        .withPluginClasspath()
        // GitHub Actions sets CI=true, which makes the task strict by default. The samples must not depend on it.
        .withEnvironment(System.getenv() - "CI")
        .withArguments("checkComposeStability", "--stacktrace", *arguments)

    private fun assertFails(
        root: File,
        vararg arguments: String,
        expected: String,
    ) {
        val result = runner(root, *arguments).buildAndFail()
        assertTrue("Missing '$expected' in:\n${result.output}", expected in result.output)
    }

    @Test
    fun aStableReportPasses() {
        val result = runner(project()).build()
        assertTrue(result.output, "BUILD SUCCESSFUL" in result.output)
    }

    @Test
    fun anUnstableParameterFails() {
        val unstable = cleanComposables.replace("stable title: String", "titles: List<String>")
        assertFails(project(composables = unstable), expected = "titles: List<String>")
    }

    @Test
    fun anEmptyReportInAModuleWithComposablesFailsInStrictMode() {
        assertFails(project(composables = ""), "--strict", expected = "QUAL-6")
    }

    @Test
    fun aMissingReportInAModuleWithComposablesFailsInStrictMode() {
        assertFails(project(composables = null), "--strict", expected = "QUAL-6")
    }

    @Test
    fun anEmptyReportOnlyWarnsWhileWorking() {
        val result = runner(project(composables = "")).build()
        assertTrue(result.output, "QUAL-6" in result.output)
    }

    @Test
    fun aModuleWithoutComposablesNeedsNoReport() {
        val result = runner(project(composables = null, withComposableSource = false), "--strict").build()
        assertTrue(result.output, "BUILD SUCCESSFUL" in result.output)
    }

    @Test
    fun theReportsOfTheTestsAreIgnored() {
        val unstableTestReport = cleanComposables.replace("stable title: String", "titles: List<String>")
        val result = runner(project(testReport = unstableTestReport)).build()
        assertTrue(result.output, "BUILD SUCCESSFUL" in result.output)
    }
}
