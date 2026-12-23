plugins {
    id("vndba.jvm.library")
}

// Test code only: a module reaches this one from a test configuration (ARCH-DEP-11).
dependencies {
    // `api`: `TestAppDispatchers` is an `AppDispatchers`.
    api(projects.core.common)
    // `api`: `FakeAppInfo` is an `AppInfo`.
    api(projects.core.info)
    // `api`: `RecordingErrorReporter` is an `ErrorReporter`.
    api(projects.core.logging)
    // `api`: the default dispatcher of `TestAppDispatchers` is a test one.
    api(libs.kotlinx.coroutines.test)
    // `api`: `bodyJson` returns a `JsonElement`.
    api(libs.kotlinx.serialization.json)
    // `api`: `jsonResponse` extends `MockRequestHandleScope`.
    api(libs.ktor.client.mock)
    // `api`: `MainDispatcherRule` is a JUnit rule.
    api(libs.junit)
}
