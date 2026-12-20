import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register

/**
 * Contract tests call the real VNDB API: `test` never runs a `*ContractTest` class, and the task `contractTest` runs
 * only those. No other task depends on it, so `check` never runs it (`L2-I13`, `API-TEST-3`, `TEST-9`).
 *
 * Applied by `vndba.jvm.library`. It is a plugin of its own, and not a private function of that one, so that
 * `ContractTestTaskTest` can apply it to a project that has only the `java` plugin (errata E3).
 */
class ContractTestConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("java")
            val testSourceSet = extensions.getByType<SourceSetContainer>().getByName("test")
            tasks.named<Test>("test") { filter { excludeTestsMatching("*ContractTest") } }
            tasks.register<Test>("contractTest") {
                group = "verification"
                description = "Runs the contract tests against the real VNDB API. Authenticated ones need VNDB_TOKEN."
                testClassesDirs = testSourceSet.output.classesDirs
                classpath = testSourceSet.runtimeClasspath
                filter {
                    includeTestsMatching("*ContractTest")
                    isFailOnNoMatchingTests = false
                }
                outputs.upToDateWhen { false }
            }
        }
    }
}
