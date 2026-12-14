plugins {
    id("vndba.jvm.library")
    // KSP is applied only so that `kspTest` can generate the DAO implementations of the test database
    // (ARCH-DATA-5). The main source set has no annotation processing: the generated code lives in `:app`.
    alias(libs.plugins.ksp)
}

dependencies {
    implementation(projects.core.common)

    // `api`: a DAO with `@RawQuery` needs `RoomRawQuery`, which lives in the runtime (ARCH-DATA-3).
    api(libs.room3.runtime)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.koin.core)

    testImplementation(libs.sqlite.bundled)
    testImplementation(libs.kotlinx.coroutines.test)
    kspTest(libs.room3.compiler)
}
