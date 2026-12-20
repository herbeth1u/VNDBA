plugins {
    id("vndba.jvm.library")
    // Only for the `@Serializable` samples of `NetworkJsonTest`: the module has no DTO.
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    // `api`: `createHttpClient` and `HttpCaller` expose `HttpClient`, `HttpRequestBuilder` and `HttpResponse`.
    api(libs.ktor.client.core)
    // `api`: `createOkHttpClient` returns an `OkHttpClient` and takes `Cache`, `ConnectionSpec` and `Interceptor`.
    api(libs.okhttp)
    // `api`: `TokenBucket.acquire` and `HttpCaller.execute` are suspend functions.
    api(libs.kotlinx.coroutines.core)
    // `api`: `NetworkJson` is a `Json`.
    api(libs.kotlinx.serialization.json)
    // `api`: `NetworkException` has the supertype `ExpectedFailure`.
    api(projects.core.logging)

    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.ktor.client.encoding)
    implementation(libs.ktor.client.logging)

    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.mockwebserver3)
    testImplementation(libs.kotlinx.coroutines.test)
}
