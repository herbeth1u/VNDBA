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

            // REL-3: read through providers, so that the configuration cache knows that the build depends on them.
            val signingResult = ReleaseSigningRules.resolve { name -> providers.environmentVariable(name).orNull }
            if (signingResult is ReleaseSigningResult.Incomplete) {
                // Only the names are printed, never a value (SEC-2). The release workflow also checks the APK signature.
                logger.warn(
                    "The release signing variables are incomplete (${signingResult.missing.joinToString()} missing): " +
                        "the release APK stays unsigned.",
                )
            }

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
                // The signing configuration exists only when every variable is present (REL-3, BUILD-10).
                val releaseSigning = (signingResult as? ReleaseSigningResult.Complete)?.signing
                if (releaseSigning != null) {
                    signingConfigs {
                        create("release") {
                            storeFile = file(releaseSigning.keystorePath)
                            storePassword = releaseSigning.storePassword
                            keyAlias = releaseSigning.keyAlias
                            keyPassword = releaseSigning.keyPassword
                        }
                    }
                }
                val usesDebugKey =
                    signsReleaseWithDebugKey(
                        property = providers.gradleProperty(DEBUG_SIGNED_RELEASE_PROPERTY).orNull,
                        isCi = providers.environmentVariable("CI").orNull == "true",
                        hasReleaseKey = releaseSigning != null,
                    )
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
                        if (releaseSigning != null) {
                            signingConfig = signingConfigs.getByName("release")
                        } else if (usesDebugKey) {
                            signingConfig = signingConfigs.getByName("debug")
                        }
                    }
                }
            }
        }
    }
}
