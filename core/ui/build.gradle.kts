plugins {
    id("vndba.android.library")
    id("vndba.compose")
}

android {
    namespace = "org.vndba.core.ui"
}

dependencies {
    // `FastScroller` takes an ImmutableList.
    api(libs.kotlinx.collections.immutable)
    implementation(libs.androidx.activity.compose)
    // Brings `PaneScaffoldDirective`.
    implementation(libs.androidx.compose.material3.adaptive.navigation3)
}
