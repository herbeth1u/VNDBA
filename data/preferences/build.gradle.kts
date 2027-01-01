plugins {
    id("vndba.jvm.library")
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.info)
    implementation(projects.core.logging)
    // `api`: `UserPreferences` has a set of `Language` and a set of `Platform`.
    api(projects.support.vndbmodel)
    // `api`: `Flow` is in the public signatures.
    api(libs.kotlinx.coroutines.core)

    // The file of the preferences. It is not encrypted: it holds no secret (ADR 0031).
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.koin.core)

    testImplementation(projects.core.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    // The class under test comes from the real Koin module (`TEST-13`).
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
}
