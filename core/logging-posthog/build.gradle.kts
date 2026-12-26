plugins {
    id("vndba.jvm.library")
    // Only for the `@Serializable` sample of `PostHogFeatureFlagReaderTest`: the module has no DTO.
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    // `api`: `postHogModule` binds `Analytics` and `FeatureFlagReader`.
    api(projects.core.logging)

    implementation(projects.core.common)
    implementation(projects.core.info)
    implementation(projects.core.network)
    // The only module that depends on it (`TEL-2`).
    implementation(libs.posthog)
    // The conversion of the flags.
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.koin.core)

    testImplementation(projects.core.testing)
    testImplementation(libs.mockwebserver3)
    // The class under test comes from the real Koin module (`TEST-13`).
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
    testImplementation(libs.kotlinx.coroutines.test)
}
