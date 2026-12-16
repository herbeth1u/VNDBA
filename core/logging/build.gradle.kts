plugins {
    id("vndba.jvm.library")
}

dependencies {
    // `api`: `onEachReporting` and the exception handler expose `Flow`, `CoroutineScope` and `CoroutineExceptionHandler`.
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
