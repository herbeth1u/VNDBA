plugins {
    id("vndba.jvm.library")
}

// Test code only: a module reaches this one from a test configuration (ARCH-DEP-11).
dependencies {
    // `api`: a module that uses `FakeVndbServer` also needs the generic doubles.
    api(projects.core.testing)
    // `api`: `VndbApi` and `VndbClientSettings` are in the public signatures.
    api(projects.support.vndbclient)
    // `api`: `FakeVndbServer.module` is a Koin `Module`.
    api(libs.koin.core)

    // `requireToken` skips a test with `assumeTrue`.
    implementation(libs.junit)
    // The `MockEngine` client installs the same `ContentNegotiation` as `createHttpClient`.
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
}
