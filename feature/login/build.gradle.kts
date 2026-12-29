plugins {
    id("vndba.android.library")
    id("vndba.compose")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "org.vndba.feature.login"
}

dependencies {
    implementation(projects.domain.designsystem)
    implementation(projects.domain.session)
    implementation(projects.domain.web)
    implementation(projects.data.session)
    implementation(projects.data.config)
    implementation(projects.core.common)
    implementation(projects.core.logging)
    implementation(projects.core.network)
    implementation(projects.core.ui)

    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.koin.core)
    implementation(libs.koin.core.viewmodel)
    implementation(libs.koin.compose.viewmodel)

    testImplementation(projects.core.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
    testImplementation(libs.mockk)
}
