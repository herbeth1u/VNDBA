plugins {
    id("vndba.jvm.library")
    alias(libs.plugins.kotlin.serialization)
    // KSP is applied only so that `kspTest` can generate the DAO implementation of the test database
    // (ARCH-DATA-5). The main source set has no annotation processing: the generated code lives in `:app`.
    alias(libs.plugins.ksp)
}

dependencies {
    // `implementation`: `AppDispatchers` and `ErrorReporter` are constructor parameters of an internal class.
    implementation(projects.core.common)
    implementation(projects.core.logging)
    // `api`: `VnId`, `Page` and the other shared types are in the public signatures, and a feature reaches them
    // through this line only (ARCH-DEP-10).
    api(projects.support.vndbmodel)
    // `api`: `Flow` is in the public signatures.
    api(libs.kotlinx.coroutines.core)
    // `api`: the entities and the DAO are public, and `:app` lists them in its `@Database` (ARCH-DATA-3).
    api(libs.room3.runtime)

    // `implementation`: no consumer sees `VndbApi`, a filter or a query.
    implementation(projects.support.vndbclient)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.koin.core)

    testImplementation(libs.sqlite.bundled)
    // A `MockEngine` client of the tests installs the same `ContentNegotiation` as `createHttpClient` (errata E5).
    testImplementation(libs.ktor.client.content.negotiation)
    testImplementation(libs.ktor.serialization.kotlinx.json)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.kotlinx.coroutines.test)
    // `Module.verify()` and `get()` for the negative controls of the includes (QUAL-2, errata E9).
    testImplementation(libs.koin.test)
    kspTest(libs.room3.compiler)
}
