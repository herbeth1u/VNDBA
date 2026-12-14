plugins {
    id("vndba.android.application")
    id("vndba.compose")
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

dependencies {
    implementation(projects.feature.vnlist)
    implementation(projects.domain.designsystem)
    implementation(projects.data.vnlist)
    implementation(projects.core.common)

    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)
    implementation(libs.koin.core)

    testImplementation(libs.konsist)
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
}
