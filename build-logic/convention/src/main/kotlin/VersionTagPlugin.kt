import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault

/**
 * `checkVersionTag` (BUILD-7, BUILD-8), applied to the root project: `./gradlew checkVersionTag --tag=v5.0.0`.
 * In the `release` workflow the tag is the name of the pushed ref. Without `--tag` the task fails, so a missing
 * argument cannot pass silently.
 */
class VersionTagPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        require(target == target.rootProject) { "vndba.version.tag is applied to the root project only" }
        target.tasks.register("checkVersionTag", CheckVersionTag::class.java) {
            group = "verification"
            description = "Fails when the tag vX.Y.Z differs from versionName or versionCode breaks the formula."
            appBuildFile.set(target.layout.projectDirectory.file("app/build.gradle.kts"))
            otherBuildFiles.from(
                target.fileTree(target.layout.projectDirectory) {
                    // The build scripts, and the convention plugins that configure `defaultConfig` (BUILD-7).
                    include(
                        "**/*.gradle.kts",
                        "gradle.properties",
                        "build-logic/convention/src/main/**/*ConventionPlugin.kt",
                        "build-logic/convention/src/main/**/AndroidConfiguration.kt",
                    )
                    exclude("app/build.gradle.kts", "**/build/**", "**/.gradle/**", "_analysis/**")
                },
            )
            report.set(target.layout.buildDirectory.file("version-tag/result.txt"))
        }
    }
}

@DisableCachingByDefault(because = "It only reads small text files")
abstract class CheckVersionTag : DefaultTask() {
    // Optional for Gradle, mandatory for the task: a missing tag gets a clear message instead of a validation error.
    @get:Input
    @get:Optional
    abstract val tag: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val appBuildFile: RegularFileProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val otherBuildFiles: ConfigurableFileCollection

    @get:OutputFile
    abstract val report: RegularFileProperty

    @Option(option = "tag", description = "The release tag, for example v5.0.0.")
    fun useTag(value: String) = tag.set(value)

    @TaskAction
    fun check() {
        val requestedTag = tag.orNull ?: throw GradleException("Pass the release tag: ./gradlew checkVersionTag --tag=vX.Y.Z")
        val violations =
            VersionRules.check(appBuildFile.get().asFile.readText(), requestedTag) +
                otherBuildFiles.files.flatMap { VersionRules.strayAssignments(it.name, it.readText()) }
        report.get().asFile.apply {
            parentFile.mkdirs()
            writeText(violations.joinToString("\n", postfix = if (violations.isEmpty()) "" else "\n"))
        }
        if (violations.isNotEmpty()) {
            throw GradleException(
                "The version check failed:\n" + violations.joinToString("\n") { " - $it" } +
                    "\nSee docs/architecture/build-and-toolchain.md (BUILD-7, BUILD-8).",
            )
        }
    }
}
