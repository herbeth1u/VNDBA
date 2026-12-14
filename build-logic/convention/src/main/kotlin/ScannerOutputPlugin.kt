import java.io.File
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault

/**
 * `checkScannerOutput` (QUAL-9, FDR-5), applied to the root project. The `release-build` workflow runs the F-Droid
 * scanner on the release APK, keeps its exit code, stdout and stderr in files, and gives them to this task:
 *
 * `./gradlew checkScannerOutput --exit-code=0 --json-file=scanner.json --log-file=scanner.log`
 *
 * The task never runs the scanner itself, because fdroidserver is a Python tool that needs Linux. A missing option
 * fails, so the step cannot pass by being called without its inputs.
 */
class ScannerOutputPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        require(target == target.rootProject) { "vndba.scanner.output is applied to the root project only" }
        target.tasks.register("checkScannerOutput", CheckScannerOutput::class.java) {
            group = "verification"
            description = "Fails when the F-Droid scanner run on the release APK reports a problem (QUAL-9)."
        }
    }
}

@DisableCachingByDefault(because = "It reads files that the workflow writes outside the build")
abstract class CheckScannerOutput : DefaultTask() {
    // Optional for Gradle, mandatory for the task: a missing option gets a clear message.
    @get:Input
    @get:Optional
    abstract val exitCode: Property<String>

    @get:Input
    @get:Optional
    abstract val jsonFile: Property<String>

    @get:Input
    @get:Optional
    abstract val logFile: Property<String>

    @Option(option = "exit-code", description = "The exit code of `fdroid scanner --exit-code`.")
    fun useExitCode(value: String) = exitCode.set(value)

    @Option(option = "json-file", description = "The file that holds the stdout of the scanner (its JSON).")
    fun useJsonFile(value: String) = jsonFile.set(value)

    @Option(option = "log-file", description = "The file that holds the stderr of the scanner (its log).")
    fun useLogFile(value: String) = logFile.set(value)

    @TaskAction
    fun check() {
        val usage = "Usage: ./gradlew checkScannerOutput --exit-code=<n> --json-file=<path> --log-file=<path>"
        val code =
            exitCode.orNull?.trim()?.toIntOrNull()
                ?: throw GradleException("Pass the exit code of the scanner as a number. $usage")
        val json = readInput(jsonFile.orNull, "--json-file", usage)
        val log = readInput(logFile.orNull, "--log-file", usage)
        val violations = ScannerRules.check(code, json, log)
        if (violations.isNotEmpty()) {
            throw GradleException(
                "The F-Droid scanner check failed:\n" + violations.joinToString("\n") { " - $it" } +
                    "\nSee docs/process/fdroid.md (FDR-5) and docs/architecture/quality-gates.md (QUAL-9).",
            )
        }
        logger.lifecycle("The F-Droid scanner reported no problem.")
    }

    private fun readInput(
        path: String?,
        option: String,
        usage: String,
    ): String {
        if (path == null) throw GradleException("Pass $option. $usage")
        val file = File(path)
        if (!file.isFile) throw GradleException("The file given to $option does not exist: $path")
        return file.readText()
    }
}
