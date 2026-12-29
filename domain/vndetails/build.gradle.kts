plugins {
    id("vndba.jvm.library")
}

dependencies {
    // `api`: `VnDetailsRepository` is in the public constructor, and `VnId` in the public signature.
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
