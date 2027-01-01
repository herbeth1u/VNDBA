plugins {
    id("vndba.jvm.library")
}

dependencies {
    // `api`: `Account`, `Session` and `SessionRepository` are in the public signatures.
    api(projects.data.session)
    implementation(projects.data.vnlist)
    implementation(projects.data.vndetails)
    implementation(projects.data.character)
    implementation(projects.data.release)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.koin.core)

    // The tests name `NetworkException`, which no production code of this module does (errata E5 of lot L4).
    testImplementation(projects.core.network)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
    testImplementation(libs.mockk)
}
