plugins {
    id("vndba.android.library")
    id("vndba.compose")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "org.vndba.feature.vndetails"
}

dependencies {
    implementation(projects.domain.descriptionparser)
    implementation(projects.domain.designsystem)
    implementation(projects.domain.vndetails)
    implementation(projects.domain.vnformatting)
    implementation(projects.domain.web)
    implementation(projects.data.vndetails)
    implementation(projects.data.vnlist)
    implementation(projects.data.session)
    implementation(projects.data.preferences)
    implementation(projects.core.common)
    implementation(projects.core.logging)
    implementation(projects.core.media)
    implementation(projects.core.network)
    implementation(projects.core.ui)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.compose.material3.adaptive.navigation3)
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
