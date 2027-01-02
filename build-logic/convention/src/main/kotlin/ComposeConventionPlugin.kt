import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Set to `true` by Android Studio for a Gradle sync, and for nothing else. */
private const val IDE_SYNC_PROPERTY = "idea.sync.active"

/** Compose for an Android module: the compiler plugin, the BOM, and the stability reports of QUAL-5. */
class ComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
            pluginManager.apply("vndba.compose.stability")

            dependencies {
                val bom = libs.findLibrary("androidx-compose-bom").get()
                add("implementation", platform(bom))
                add("implementation", libs.findLibrary("androidx-compose-ui").get())
                add("implementation", libs.findLibrary("androidx-compose-material3").get())
                add("implementation", libs.findLibrary("androidx-compose-ui-tooling-preview").get())
                add("debugImplementation", platform(bom))
                add("debugImplementation", libs.findLibrary("androidx-compose-ui-tooling").get())
                // The previews need `ComposeViewAdapter` of ui-tooling in the variant that is selected in Android Studio.
                // Android Studio reads the dependencies during a sync only, so `release` gets ui-tooling there and never
                // in a build: the release APK does not contain it.
                if (providers.systemProperty(IDE_SYNC_PROPERTY).orNull == "true") {
                    add("releaseImplementation", libs.findLibrary("androidx-compose-ui-tooling").get())
                }
            }
        }
    }
}
