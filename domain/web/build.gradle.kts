plugins {
    id("vndba.android.library")
}

android {
    namespace = "org.vndba.domain.web"
}

dependencies {
    implementation(libs.androidx.browser)
}
