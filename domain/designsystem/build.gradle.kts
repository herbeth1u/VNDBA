plugins {
    id("vndba.android.library")
    id("vndba.compose")
}

android {
    namespace = "org.vndba.domain.designsystem"
}

dependencies {
    implementation(projects.core.media)
    // `api`: `GlassBackdrop` is in the public signatures.
    api(projects.core.ui)
    // `UiText` exposes ImmutableList in its public API.
    api(libs.kotlinx.collections.immutable)
    // The gallery: the document of a saved image, and the bars of its window.
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)

    testImplementation(libs.kotlinx.coroutines.test)
}
