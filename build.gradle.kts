// The plugins used by the convention plugins of build-logic are declared here with `apply false`, so that they
// share one class loader with the plugins applied in the modules (BUILD-6: versions come from the catalog only).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room3) apply false
    alias(libs.plugins.spotless) apply false
    alias(libs.plugins.detekt) apply false
    // The guards that look at the whole project: `checkModuleGraph` (architecture test 1) and `checkVersionTag`.
    id("vndba.module.graph")
    id("vndba.version.tag")
    id("vndba.scanner.output")
    id("vndba.instrumented.test.results")
}

// `./gradlew test` also runs the tests of build-logic: the unit tests of the rules and the TestKit samples that make
// each guard fail (QUAL-7). A task of an included build is not run by the name `test` alone.
tasks.register("test") {
    group = "verification"
    description = "Runs the tests of build-logic. The modules have their own test tasks."
    dependsOn(gradle.includedBuild("build-logic").task(":convention:test"))
}
