import java.io.File
import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Gate G5 for `checkScannerOutput`: it passes on the output of a clean scan and fails on each faulty sample, including
 * when it is called without its inputs. The samples are files, as the `release-build` workflow writes them.
 */
class ScannerOutputTaskTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val cleanLog = ScannerRules.scanLines.joinToString("\n", postfix = "\n")

    private fun project(): File {
        val root = folder.newFolder()
        File(root, "settings.gradle.kts").writeText("rootProject.name = \"sample\"\n")
        File(root, "build.gradle.kts").writeText("plugins { id(\"vndba.scanner.output\") }\n")
        return root
    }

    private fun sample(
        root: File,
        json: String = "{}\n",
        log: String = cleanLog,
    ): List<String> {
        val jsonFile = File(root, "scanner.json").apply { writeText(json) }
        val logFile = File(root, "scanner.log").apply { writeText(log) }
        return listOf("--json-file=${jsonFile.absolutePath}", "--log-file=${logFile.absolutePath}")
    }

    private fun runner(
        root: File,
        vararg arguments: String,
    ) = GradleRunner
        .create()
        .withProjectDir(root)
        .withPluginClasspath()
        .withArguments("checkScannerOutput", "--stacktrace", *arguments)

    @Test
    fun aCleanScanPasses() {
        val root = project()
        val result = runner(root, "--exit-code=0", *sample(root).toTypedArray()).build()
        assertTrue(result.output, "reported no problem" in result.output)
    }

    @Test
    fun aScanThatFoundProblemsFails() {
        val root = project()
        val files = sample(root, log = "$cleanLog\nFound 2 problems in app.apk\n")
        val result = runner(root, "--exit-code=1", *files.toTypedArray()).buildAndFail()
        assertTrue(result.output, "exited with code 1" in result.output && "reports problems" in result.output)
    }

    @Test
    fun aJsonThatIsNotEmptyFails() {
        val root = project()
        val files = sample(root, json = "{\"org.vndba.app\": {}}")
        val result = runner(root, "--exit-code=0", *files.toTypedArray()).buildAndFail()
        assertTrue(result.output, "not '{}'" in result.output)
    }

    @Test
    fun aScanThatDidNotRunFails() {
        val root = project()
        val files = sample(root, log = "")
        val result = runner(root, "--exit-code=0", *files.toTypedArray()).buildAndFail()
        assertTrue(result.output, "may not have run" in result.output)
    }

    @Test
    fun aMissingExitCodeFails() {
        val root = project()
        val result = runner(root, *sample(root).toTypedArray()).buildAndFail()
        assertTrue(result.output, "exit code of the scanner" in result.output)
    }

    @Test
    fun aMissingLogFileFails() {
        val root = project()
        val json = sample(root).first()
        val result = runner(root, "--exit-code=0", json).buildAndFail()
        assertTrue(result.output, "Pass --log-file" in result.output)
    }

    @Test
    fun aFileThatDoesNotExistFails() {
        val root = project()
        val files = sample(root)
        val result =
            runner(root, "--exit-code=0", files.first(), "--log-file=${File(root, "nope.log").absolutePath}").buildAndFail()
        assertTrue(result.output, "does not exist" in result.output)
    }
}
