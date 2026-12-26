plugins {
    id("vndba.jvm.library")
}

dependencies {
    // `api`: the three Repositories are in the public constructors.
    api(projects.data.preferences)
    api(projects.data.config)
    api(projects.data.telemetry)
    // `api`: `ErrorReporter` and `TelemetrySettings` are in the public signatures.
    api(projects.core.logging)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.koin.core)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
    testImplementation(libs.mockk)
}
