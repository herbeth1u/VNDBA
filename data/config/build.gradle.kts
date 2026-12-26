plugins {
    id("vndba.jvm.library")
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.info)
    implementation(projects.core.logging)
    // `api`: `Flow` is in the public signatures.
    api(libs.kotlinx.coroutines.core)

    // The file of the remote configuration. It is not encrypted: a flag never holds a secret.
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.koin.core)

    testImplementation(projects.core.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    // The class under test comes from the real Koin module (`TEST-13`).
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
}
