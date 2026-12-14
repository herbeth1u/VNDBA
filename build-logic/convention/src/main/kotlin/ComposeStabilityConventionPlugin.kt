import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

/**
 * Writes the Compose compiler reports of every Kotlin compile task to its own folder,
 * `<module>/build/compose_reports/<taskName>` (QUAL-5). Without one folder per task, the compilation of the unit
 * tests overwrites the report of the main source set. It also adds the `checkComposeStability` task that reads them
 * ([ComposeStabilityCheckPlugin]).
 */
class ComposeStabilityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("vndba.compose.stability.check")
            tasks.withType<KotlinCompilationTask<*>>().configureEach {
                val reports = layout.buildDirectory.dir("compose_reports/$name")
                compilerOptions.freeCompilerArgs.addAll(
                    reports.map {
                        listOf(
                            "-P",
                            "plugin:androidx.compose.compiler.plugins.kotlin:reportsDestination=${it.asFile.path}",
                            "-P",
                            "plugin:androidx.compose.compiler.plugins.kotlin:metricsDestination=${it.asFile.path}",
                        )
                    },
                )
            }
        }
    }
}
