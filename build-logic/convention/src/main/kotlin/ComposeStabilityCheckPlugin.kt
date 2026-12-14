import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault

/**
 * `checkComposeStability` (QUAL-5, QUAL-6): reads the reports that [ComposeStabilityConventionPlugin] makes the
 * compiler write, and applies [ComposeStabilityRules]. It does not reference any Kotlin Gradle plugin class, so a
 * TestKit sample can apply it with fake reports.
 *
 * Run it with `--no-build-cache`: a cache hit leaves the report files missing. The reports are incremental, so an
 * empty report after an incremental compile is only a warning locally. With `--strict` (or `CI=true`) a module that
 * has `@Composable` sources and an empty or missing report fails (QUAL-6).
 */
class ComposeStabilityCheckPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.tasks.register("checkComposeStability", CheckComposeStability::class.java) {
            group = "verification"
            description = "Fails when a composable parameter or a UiState is not reported stable (QUAL-5)."
            reports.from(
                target.fileTree(target.layout.buildDirectory.dir("compose_reports")) {
                    include("**/*-composables.txt", "**/*-classes.txt")
                    // Only the main source set is checked: the tests may use unstable fixtures.
                    exclude("**/*Test*/**")
                },
            )
            sources.from(target.fileTree("src/main") { include("**/*.kt") })
            strict.convention(target.providers.environmentVariable("CI").map { it == "true" }.orElse(false))
            projectName.set(target.path)
            report.set(target.layout.buildDirectory.file("compose_stability/result.txt"))
            // The main compilation writes the reports: Android debug variant, or the plain JVM one.
            dependsOn(target.tasks.matching { it.name == "compileDebugKotlin" || it.name == "compileKotlin" })
        }
    }
}

@DisableCachingByDefault(because = "The reports it reads are not cacheable outputs")
abstract class CheckComposeStability : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val reports: ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:Input
    abstract val strict: Property<Boolean>

    @get:Input
    abstract val projectName: Property<String>

    @get:OutputFile
    abstract val report: RegularFileProperty

    @Option(option = "strict", description = "Fail on an empty report in a module that has composables (CI).")
    fun useStrictReports(value: Boolean) = strict.set(value)

    @TaskAction
    fun check() {
        val composables = reports.files.filter { it.name.endsWith("-composables.txt") }.joinToString("\n") { it.readText() }
        val classes = reports.files.filter { it.name.endsWith("-classes.txt") }.joinToString("\n") { it.readText() }
        val sourceTexts = sources.files.map { it.readText() }
        val declared = sourceTexts.flatMapTo(mutableSetOf()) { ComposeStabilityRules.declaredTypes(it) }
        val result = ComposeStabilityRules.check(composables, classes, declared)
        val violations = result.violations.toMutableList()

        // The reports are incremental: what is missing from them is a failure in CI and a warning while working.
        val incomplete = result.incomplete.toMutableList()
        if (sourceTexts.any { "@Composable" in it } && composables.isBlank()) {
            incomplete += "${projectName.get()} has @Composable sources but an empty or missing stability report (QUAL-6)"
        }
        if (strict.get()) {
            violations += incomplete
        } else {
            incomplete.forEach { logger.warn("$it. Not a failure while working: the reports are incremental.") }
        }

        report.get().asFile.apply {
            parentFile.mkdirs()
            writeText(violations.joinToString("\n", postfix = if (violations.isEmpty()) "" else "\n"))
        }
        if (violations.isNotEmpty()) {
            throw GradleException(
                "Compose stability check failed in ${projectName.get()}:\n" +
                    violations.joinToString("\n") { " - $it" } +
                    "\nSee docs/architecture/state-and-viewmodels.md (ARCH-STATE-12).",
            )
        }
    }
}
