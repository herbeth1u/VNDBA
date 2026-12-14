plugins {
    id("vndba.android.library")
    id("vndba.compose")
}

android {
    namespace = "org.vndba.feature.vnlist"
}

dependencies {
    implementation(projects.data.vnlist)
    implementation(projects.domain.designsystem)
    implementation(projects.core.common)
}
