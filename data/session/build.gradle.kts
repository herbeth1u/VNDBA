plugins {
    id("vndba.jvm.library")
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.info)
    implementation(projects.core.logging)
    implementation(projects.core.network)
    // `api`: `VnId`, `Page` and the other shared types are in the public signatures, and a feature reaches them
    // through this line only (ARCH-DEP-10).
    api(projects.support.vndbmodel)
    // `api`: `Flow` is in the public signatures.
    api(libs.kotlinx.coroutines.core)

    // The remote settings of the VNDB client, which this module hands to it.
    implementation(projects.data.config)
    // `implementation`: no consumer sees `VndbApi`, a filter or a query.
    implementation(projects.support.vndbclient)
    // The session file, encrypted as a whole by the `Aead` that `:app` provides (`SEC-1`, ADR 0025).
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.datastore.tink)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.koin.core)

    testImplementation(projects.support.vndbtesting)
    testImplementation(libs.kotlinx.coroutines.test)
    // The class under test comes from the real Koin module (`TEST-13`).
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
}
