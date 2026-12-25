import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

// Not `kotlin-dsl`: its plugin marker exists on the Gradle Plugin Portal only, and the Portal failed to serve it in
// CI jobs that start together (ADR 0018). The plugins below resolve from Maven Central.
plugins {
    `java-gradle-plugin`
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.samWithReceiver)
}

// What `kotlin-dsl` does for Gradle's `Action` lambdas: inside `register(...) { }` and similar, `this` is the object.
samWithReceiver {
    annotation("org.gradle.api.HasImplicitReceiver")
}

group = "org.vndba.buildlogic"

// BUILD-3: the one source of truth for the JDK is gradle/gradle-daemon-jvm.properties. The build of build-logic
// reads it too, with a provider that Gradle tracks as a configuration input.
val jdkVersion: Int =
    providers
        .fileContents(layout.projectDirectory.file("../../gradle/gradle-daemon-jvm.properties"))
        .asText
        .map { text ->
            Regex("^toolchainVersion=(\\d+)\\s*$", RegexOption.MULTILINE)
                .find(text)
                ?.groupValues
                ?.get(1)
                ?.toInt()
                ?: error("gradle/gradle-daemon-jvm.properties has no line 'toolchainVersion=<number>'")
        }.get()

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(jdkVersion)
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget(jdkVersion.toString())
        // The plugin classes run on the Kotlin runtime that Gradle embeds (2.4 for Gradle 9.9.4, `./gradlew --version`),
        // which is older than the Kotlin of the project: compile against that API level, as `kotlin-dsl` does.
        apiVersion = KotlinVersion.KOTLIN_2_4
        languageVersion = KotlinVersion.KOTLIN_2_4
    }
}

dependencies {
    implementation(gradleKotlinDsl())
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.compiler.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.room3.gradlePlugin)
    compileOnly(libs.spotless.gradlePlugin)
    compileOnly(libs.detekt.gradlePlugin)

    testImplementation(libs.junit)
    testImplementation(gradleTestKit())
}

tasks.test {
    // The TestKit builds are heavy: let them use the memory of the Gradle daemon that runs the tests.
    maxHeapSize = "1g"
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "vndba.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "vndba.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("jvmLibrary") {
            id = "vndba.jvm.library"
            implementationClass = "JvmLibraryConventionPlugin"
        }
        register("contractTest") {
            id = "vndba.contract.test"
            implementationClass = "ContractTestConventionPlugin"
        }
        register("compose") {
            id = "vndba.compose"
            implementationClass = "ComposeConventionPlugin"
        }
        register("quality") {
            id = "vndba.quality"
            implementationClass = "QualityConventionPlugin"
        }
        register("moduleGraph") {
            id = "vndba.module.graph"
            implementationClass = "ModuleGraphPlugin"
        }
        register("versionTag") {
            id = "vndba.version.tag"
            implementationClass = "VersionTagPlugin"
        }
        register("scannerOutput") {
            id = "vndba.scanner.output"
            implementationClass = "ScannerOutputPlugin"
        }
        register("instrumentedTestResults") {
            id = "vndba.instrumented.test.results"
            implementationClass = "InstrumentedTestResultsPlugin"
        }
        register("composeStabilityCheck") {
            id = "vndba.compose.stability.check"
            implementationClass = "ComposeStabilityCheckPlugin"
        }
        register("composeStability") {
            id = "vndba.compose.stability"
            implementationClass = "ComposeStabilityConventionPlugin"
        }
    }
}
