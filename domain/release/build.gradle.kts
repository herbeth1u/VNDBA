plugins {
    id("vndba.jvm.library")
}

dependencies {
    // `api`: `ReleaseRepository` is in the public constructors, and `ReleaseId` in the public signatures.
    api(projects.data.release)
    // `api`: `LinkedVn` is in the public signatures.
    api(projects.data.vndetails)
    // `api`: `RemoteConfigRepository` is in the public constructor.
    api(projects.data.config)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.koin.core)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
    testImplementation(libs.mockk)
}
