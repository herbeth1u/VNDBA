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
    implementation(project(":feature:vnlist"))
    implementation(project(":domain:designsystem"))
    implementation(project(":data:vnlist"))
    implementation(project(":core:common"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)
    implementation(libs.koin.core)

    testImplementation(libs.konsist)
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
}
