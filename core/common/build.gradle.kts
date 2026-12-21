plugins {
    id("vndba.jvm.library")
    // Only so that the tests of `SerialLayout.kt` can declare `@Serializable` classes.
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    // `api`: `AppDispatchers` exposes `CoroutineDispatcher` in its signature.
    api(libs.kotlinx.coroutines.core)
    // `api`: `SerialDescriptor` is in the signatures of `SerialLayout.kt`.
    api(libs.kotlinx.serialization.json)
}
