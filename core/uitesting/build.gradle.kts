plugins {
    id("vndba.android.library")
}

android {
    namespace = "org.vndba.core.uitesting"
}

// Test code only: a module reaches this one from a test configuration (ARCH-DEP-11).
dependencies {
    // `api`: the helpers extend `ComposeTestRule` and take a `SemanticsMatcher`.
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui.test.junit4)
}
