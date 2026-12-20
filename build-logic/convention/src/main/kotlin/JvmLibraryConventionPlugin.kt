import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/** Convention of a pure JVM module. Pure JVM modules are preferred (ARCH-MOD-10). */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")
            pluginManager.apply("vndba.quality")
            pluginManager.apply("vndba.contract.test")

            extensions.configure<KotlinJvmProjectExtension> {
                // The toolchain also gives `jvmTarget`. No vendor is set (BUILD-5).
                jvmToolchain(jdkVersion)
            }
            dependencies {
                add("testImplementation", libs.findLibrary("junit").get())
            }
        }
    }
}
