plugins {
    id("vndba.jvm.library")
    alias(libs.plugins.kotlin.serialization)
    // KSP is applied only so that `kspTest` can generate the DAO implementations of the test database
    // (ARCH-DATA-5). The main source set has no annotation processing: the generated code lives in `:app`.
    alias(libs.plugins.ksp)
}

// ARCH-DATA-3: the one exception to "KSP in `:app` only": the schema location of the migration test database
// (`MigrationTestDatabase`), which `MigrationTestHelper` reads. The real schema stays in `:app`.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(projects.core.common)
    // `api`: `VnId`, `Page` and the other shared types are in the public signatures, and a feature reaches them
    // through this line only (ARCH-DEP-10).
    api(projects.support.vndbmodel)
    // `implementation`: no consumer sees `VndbApi`, a filter or a query.
    implementation(projects.support.vndbclient)

    // `api`: a DAO with `@RawQuery` needs `RoomRawQuery`, which lives in the runtime (ARCH-DATA-3).
    api(libs.room3.runtime)
    // `api`: `Flow` is in the public signatures of the Repository.
    api(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.koin.core)

    testImplementation(libs.sqlite.bundled)
    // `MigrationTestHelper` for the test of the migration mechanism (L3-I20); it does not run in `:app` (H5).
    testImplementation(libs.room3.testing)
    // A `MockEngine` client of the tests installs the same `ContentNegotiation` as `createHttpClient` (errata E5).
    testImplementation(libs.ktor.client.content.negotiation)
    testImplementation(libs.ktor.serialization.kotlinx.json)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.kotlinx.coroutines.test)
    // `Module.verify()` for the negative controls of the includes (QUAL-2, errata E9).
    testImplementation(libs.koin.test)
    kspTest(libs.room3.compiler)
}
