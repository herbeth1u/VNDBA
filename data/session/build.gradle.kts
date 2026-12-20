plugins {
    id("vndba.jvm.library")
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    // `api`: `VnId`, `Page` and the other shared types are in the public signatures, and a feature reaches them
    // through this line only (ARCH-DEP-10).
    api(projects.support.vndbmodel)
    // `api`: `Flow` is in the public signatures.
    api(libs.kotlinx.coroutines.core)

    // `implementation`: no consumer sees `VndbApi`, a filter or a query.
    implementation(projects.support.vndbclient)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.koin.core)

    // A `MockEngine` client of the tests installs the same `ContentNegotiation` as `createHttpClient` (errata E5).
    testImplementation(libs.ktor.client.content.negotiation)
    testImplementation(libs.ktor.serialization.kotlinx.json)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.kotlinx.coroutines.test)
}
