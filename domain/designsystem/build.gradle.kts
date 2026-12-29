plugins {
    id("vndba.android.library")
    id("vndba.compose")
}

android {
    namespace = "org.vndba.domain.designsystem"
}

dependencies {
    implementation(projects.core.media)
    implementation(projects.core.ui)
    // `UiText` exposes ImmutableList in its public API.
    api(libs.kotlinx.collections.immutable)

    testImplementation(libs.kotlinx.coroutines.test)
}
