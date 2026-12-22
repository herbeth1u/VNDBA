plugins {
    id("vndba.android.library")
}

android {
    namespace = "org.vndba.domain.web"
}

dependencies {
    implementation(libs.androidx.browser)
    implementation(libs.androidx.core.ktx)
}
