plugins {
    id("vndba.jvm.library")
    alias(libs.plugins.kotlin.serialization)
    // KSP is applied only so that `kspTest` can generate the DAO implementations of the test database
    // (ARCH-DATA-5). The main source set has no annotation processing: the generated code lives in `:app`.
    alias(libs.plugins.ksp)
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.info)
    implementation(projects.core.logging)
    // `implementation`: the reset of the filters at startup reads one preference. No signature shows it.
    implementation(projects.data.preferences)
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
    // The file of the sort and the filters. It is not encrypted: it holds no secret (ADR 0033).
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.koin.core)

    testImplementation(libs.sqlite.bundled)
    testImplementation(projects.support.vndbtesting)
    testImplementation(libs.kotlinx.coroutines.test)
    // The class under test comes from the real Koin module (`TEST-13`).
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
    // `PreferencesRepository` belongs to another module, and no fake of it can be written (`TEST-12`).
    testImplementation(libs.mockk)
    kspTest(libs.room3.compiler)
}
