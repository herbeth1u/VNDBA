plugins {
    id("vndba.jvm.library")
}

dependencies {
    // `api`: `VnListSyncTrigger` and `VnListRepository` are in the public signatures.
    api(projects.data.vnlist)
    // `api`: `SessionRepository` is in the public constructor.
    api(projects.data.session)
    implementation(projects.core.logging)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.koin.core)

    testImplementation(projects.core.network)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
    testImplementation(libs.mockk)
}
