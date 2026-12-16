plugins {
    id("vndba.android.application")
    id("vndba.compose")
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room3)
}

android {
    namespace = "org.vndba.app"

    defaultConfig {
        applicationId = "org.vndba.app"
        // BUILD-7: literals, and nowhere else. versionCode = major * 10000 + minor * 100 + patch.
        versionCode = 50000
        versionName = "5.0.0"
    }
}

// ARCH-DATA-3: KSP, the Room plugin and the schema directory are applied in `:app` only. The extension is `room3`.
room3 {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(projects.feature.vnlist)
    implementation(projects.feature.search)
    implementation(projects.feature.explore)
    implementation(projects.feature.settings)
    implementation(projects.domain.designsystem)
    implementation(projects.data.vnlist)
    implementation(projects.core.common)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.compose.material3.adaptive)
    implementation(libs.androidx.compose.material3.adaptive.navigation3)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.koin.android)
    implementation(libs.koin.core)
    implementation(libs.room3.runtime)
    implementation(libs.sqlite.bundled)
    ksp(libs.room3.compiler)

    // The typing fixture of lot L1 lives in the debug source set only (never in the release APK).
    debugImplementation(libs.kotlinx.coroutines.core)
    debugImplementation(libs.androidx.lifecycle.viewmodel.compose)
    debugImplementation(libs.androidx.lifecycle.runtime.compose)

    testImplementation(libs.konsist)
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
    // The Koin tests build a ViewModel module of their own, so the test classpath needs these two.
    testImplementation(libs.koin.core.viewmodel)
    testImplementation(libs.androidx.lifecycle.viewmodel.compose)
    testImplementation(libs.kotlinx.coroutines.test)
}
