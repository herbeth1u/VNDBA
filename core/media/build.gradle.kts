plugins {
    id("vndba.android.library")
    id("vndba.compose")
}

android {
    namespace = "org.vndba.core.media"
}

dependencies {
    // `api`: `AppDispatchers` is in the public constructors of the use cases.
    api(projects.core.common)
    implementation(projects.core.logging)
    implementation(projects.core.network)
    // `FileProvider` and `toUri`.
    implementation(libs.androidx.core.ktx)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.koin.core)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
}
