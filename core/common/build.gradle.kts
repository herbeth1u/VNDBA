plugins {
    id("vndba.jvm.library")
}

dependencies {
    // `api`: `AppDispatchers` exposes `CoroutineDispatcher` in its signature.
    api(libs.kotlinx.coroutines.core)
}
