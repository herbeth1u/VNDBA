plugins {
    id("vndba.android.library")
    id("vndba.compose")
}

android {
    namespace = "org.vndba.feature.vnlist"
}

dependencies {
    implementation(project(":data:vnlist"))
    implementation(project(":domain:designsystem"))
    implementation(project(":core:common"))
}
