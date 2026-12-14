import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

internal const val MIN_SDK = 26
internal const val TARGET_SDK = 37

/** Configuration shared by Android applications and Android libraries (BUILD-2, BUILD-5). */
internal fun Project.configureAndroidCommon(extension: CommonExtension) {
    val jdk = jdkVersion
    extension.compileSdk {
        // compileSdk 37.2 is `release(37) { minorApiLevel = 2 }`.
        version = release(37) { minorApiLevel = 2 }
    }
    extension.defaultConfig.minSdk = MIN_SDK
    extension.compileOptions.sourceCompatibility = JavaVersion.toVersion(jdk)
    extension.compileOptions.targetCompatibility = JavaVersion.toVersion(jdk)

    // `jvmTarget` follows gradle-daemon-jvm.properties for every module (BUILD-5).
    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions.jvmTarget.set(JvmTarget.fromTarget(jdk.toString()))
    }
    dependencies {
        add("testImplementation", libs.findLibrary("junit").get())
    }
}
