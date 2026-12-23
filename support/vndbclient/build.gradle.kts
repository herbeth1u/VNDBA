plugins {
    id("vndba.jvm.library")
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    // `api`: `createVndbApi` takes an `OkHttpClient`, `HttpLogging` and `HttpCaller`; `VndbApi` exposes `TypeInfo`.
    api(projects.core.network)
    // `api`: `VndbApi` takes an `ErrorReporter`.
    api(projects.core.logging)
    // `api`: `vndbClientModule` reads `AppInfo`.
    api(projects.core.info)
    // `api`: `VnId`, `ReleasedFilterValue` and `Page` are in the signatures of the filters and of `VndbPage`.
    api(projects.support.vndbmodel)
    // `api`: `VndbPage` is `@Serializable` and `VndbApi.decode` takes a `JsonElement`.
    api(libs.kotlinx.serialization.json)
    // `api`: `VndbApi.pages` returns a `Flow` and its entry points are suspend functions.
    api(libs.kotlinx.coroutines.core)

    implementation(libs.koin.core)

    testImplementation(projects.support.vndbtesting)
    testImplementation(libs.mockwebserver3)
    testImplementation(libs.kotlinx.coroutines.test)
}
