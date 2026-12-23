import com.diffplug.gradle.spotless.KotlinExtension
import com.diffplug.gradle.spotless.SpotlessExtension
import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Formatting and static analysis for every module (QUAL-3, QUAL-4).
 *
 * Spotless has two targets so that the 120 column limit applies to `src/main` only: tests may hold a long string
 * literal, which ktlint cannot fix and which would otherwise make `spotlessApply` fail (see quality gates).
 */
class QualityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.diffplug.spotless")
            pluginManager.apply("io.gitlab.arturbosch.detekt")

            val ktlintVersion = libs.findVersion("ktlint").get().requiredVersion

            extensions.configure<SpotlessExtension> {
                kotlin {
                    target("src/main/**/*.kt")
                    ktlint(ktlintVersion)
                }
                // Hypothesis to prove at lot L0: a second Kotlin target with its own ktlint override.
                format("kotlinTest", KotlinExtension::class.java) {
                    target("src/test/**/*.kt", "src/androidTest/**/*.kt")
                    ktlint(ktlintVersion).editorConfigOverride(mapOf("max_line_length" to "off"))
                }
                kotlinGradle {
                    target("*.gradle.kts")
                    ktlint(ktlintVersion)
                }
            }

            extensions.configure<DetektExtension> {
                buildUponDefaultConfig = true
                config.setFrom(rootProject.file("config/detekt/detekt.yml"))
            }
        }
    }
}
