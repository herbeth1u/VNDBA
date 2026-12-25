import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/**
 * `checkInstrumentedTestResults` (QUAL-10), applied to the root project. `connectedDebugAndroidTest` succeeds when no
 * test runs, so the `instrumented-tests` workflow calls this task after it. The task runs no test and needs no device.
 */
class InstrumentedTestResultsPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        require(target == target.rootProject) { "vndba.instrumented.test.results is applied to the root project only" }
        target.tasks.register("checkInstrumentedTestResults", CheckInstrumentedTestResults::class.java) {
            group = "verification"
            description = "Fails when the last run of the instrumented tests of :app executed no test (QUAL-10)."
            resultsDirectory.set(target.layout.projectDirectory.dir("app/build/outputs/androidTest-results/connected"))
        }
    }
}

@DisableCachingByDefault(because = "It reads the reports of a run on a device")
abstract class CheckInstrumentedTestResults : DefaultTask() {
    // Internal: a directory that does not exist is a violation with its own message, not an input error of Gradle.
    @get:Internal
    abstract val resultsDirectory: DirectoryProperty

    @TaskAction
    fun check() {
        val reports =
            resultsDirectory
                .get()
                .asFile
                .walkTopDown()
                .filter { it.isFile && it.name.startsWith("TEST-") && it.name.endsWith(".xml") }
                .map { it.readText() }
                .toList()
        val violations = InstrumentedTestRules.check(reports)
        if (violations.isNotEmpty()) {
            throw GradleException("The instrumented test check failed:\n" + violations.joinToString("\n") { " - $it" })
        }
        logger.lifecycle("Instrumented tests executed: ${InstrumentedTestRules.executedTests(reports)}")
    }
}
