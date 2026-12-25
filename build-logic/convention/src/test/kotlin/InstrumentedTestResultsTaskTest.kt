import java.io.File
import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Gate G5 for `checkInstrumentedTestResults` (LE-I1): it passes on the report of a run with a test and fails on each
 * faulty sample. The samples are where `connectedDebugAndroidTest` writes its reports.
 */
class InstrumentedTestResultsTaskTest {
    @get:Rule
    val folder = TemporaryFolder()

    /** A project with one [report], or without a results directory when it is null. */
    private fun project(report: String?): File {
        val root = folder.newFolder()
        File(root, "settings.gradle.kts").writeText("rootProject.name = \"sample\"\n")
        File(root, "build.gradle.kts").writeText("plugins { id(\"vndba.instrumented.test.results\") }\n")
        if (report != null) {
            File(root, "app/build/outputs/androidTest-results/connected/debug/TEST-emulator-5554-_app-.xml")
                .apply { parentFile.mkdirs() }
                .writeText(report)
        }
        return root
    }

    private fun runner(root: File) =
        GradleRunner
            .create()
            .withProjectDir(root)
            .withPluginClasspath()
            .withArguments("checkInstrumentedTestResults", "--stacktrace")

    @Test
    fun aRunWithATestPasses() {
        val result = runner(project("""<testsuites><testcase name="a" /></testsuites>""")).build()
        assertTrue(result.output, "Instrumented tests executed: 1" in result.output)
    }

    @Test
    fun aRunWithoutATestFails() {
        val result = runner(project("<testsuites />")).buildAndFail()
        assertTrue(result.output, "hold no executed test" in result.output)
    }

    @Test
    fun aRunWithSkippedTestsOnlyFails() {
        val report = """<testsuites><testcase name="a"><skipped /></testcase></testsuites>"""
        val result = runner(project(report)).buildAndFail()
        assertTrue(result.output, "hold no executed test" in result.output)
    }

    @Test
    fun aMissingReportFails() {
        val result = runner(project(report = null)).buildAndFail()
        assertTrue(result.output, "did not run" in result.output)
    }
}
