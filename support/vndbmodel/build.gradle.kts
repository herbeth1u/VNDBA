plugins {
    id("vndba.jvm.library")
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    // `api`: `ImageDto` and `TitleDto` are `@Serializable`, and `VnIdSerializer` is a `KSerializer`.
    api(libs.kotlinx.serialization.json)
}
