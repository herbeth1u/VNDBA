plugins {
    id("vndba.jvm.library")
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.info)
    implementation(projects.core.logging)
    implementation(libs.kotlinx.coroutines.core)

    // The file of the anonymous identifier. It is not encrypted: it holds no secret.
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.koin.core)

    testImplementation(projects.core.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    // The class under test comes from the real Koin module (`TEST-13`).
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
}
