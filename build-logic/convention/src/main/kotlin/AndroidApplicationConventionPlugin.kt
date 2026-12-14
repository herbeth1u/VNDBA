import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Convention of the `:app` module. It never sets `versionName` or `versionCode`: both are literals in
 * `app/build.gradle.kts` because F-Droid reads them with a regular expression (BUILD-7).
 */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            pluginManager.apply("vndba.quality")

            extensions.configure<ApplicationExtension> {
                configureAndroidCommon(this)
                defaultConfig {
                    targetSdk = TARGET_SDK
                }
                // BUILD-9: reproducible release builds, nothing that differs between two builds.
                dependenciesInfo {
                    includeInApk = false
                    includeInBundle = false
                }
                // BUILD-11: one universal APK, no ABI splits.
                buildTypes {
                    release {
                        isMinifyEnabled = true
                        isShrinkResources = true
                        vcsInfo.include = false
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro",
                        )
                    }
                }
            }
        }
    }
}
