plugins {
    id("vndba.android.application")
    id("vndba.compose")
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room3)
}

// TEL-10: public by design, the same in every published build. Only `vndba.posthogToken`, on the machine of the owner,
// replaces it.
val postHogProductionToken = "phc_uCmr9y2RJG5h56vZQmNmBvMMiFsMbHszmYudj5yywgPD"

android {
    namespace = "org.vndba.app"

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "org.vndba.app"
        // BUILD-7: literals, and nowhere else. versionCode = major * 10000 + minor * 100 + patch.
        versionCode = 50000
        versionName = "5.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val token =
            resolvePostHogToken(
                production = postHogProductionToken,
                override = providers.gradleProperty(POSTHOG_TOKEN_PROPERTY).orNull,
                isCi = providers.environmentVariable("CI").orNull == "true",
            )
        buildConfigField("String", "POSTHOG_TOKEN", "\"$token\"")
    }

    // `android.util.Log` returns default values on the JVM, so a unit test can run the debug branch of AppErrorReporter.
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

// ARCH-DATA-3: KSP, the Room plugin and the schema directory are applied in `:app` only. The extension is `room3`.
room3 {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(projects.feature.vnlist)
    implementation(projects.feature.vndetails)
    implementation(projects.feature.search)
    implementation(projects.feature.explore)
    implementation(projects.feature.settings)
    implementation(projects.feature.preferences)
    implementation(projects.feature.login)
    implementation(projects.feature.welcome)
    implementation(projects.domain.designsystem)
    implementation(projects.domain.vnlist)
    implementation(projects.domain.telemetry)
    implementation(projects.domain.web)
    implementation(projects.data.vnlist)
    // The startup reaction of `AppViewModel` reads the session (ARCH-STATE-17).
    implementation(projects.data.session)
    implementation(projects.data.preferences)
    // The entities of these three modules are listed in `@Database` (ARCH-DEP-7).
    implementation(projects.data.vndetails)
    implementation(projects.data.character)
    implementation(projects.data.release)
    implementation(projects.core.common)
    // `HttpLogSink` is bound in `AppModule` (it is read in debug builds only); `NetworkException` is used by tests.
    implementation(projects.core.network)
    implementation(projects.core.media)
    implementation(projects.core.ui)
    implementation(projects.core.info)
    implementation(projects.core.logging)
    implementation(projects.core.loggingPosthog)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.compose.material3.adaptive)
    implementation(libs.androidx.compose.material3.adaptive.navigation3)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.koin.android)
    implementation(libs.koin.core)
    implementation(libs.koin.core.viewmodel)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.koin.compose.viewmodel)
    implementation(libs.room3.runtime)
    implementation(libs.sqlite.bundled)
    // Brings `Aead` and `AndroidKeystore` of Tink, which `AndroidKeystoreAead` uses (ADR 0025).
    implementation(libs.androidx.datastore.tink)
    ksp(libs.room3.compiler)

    // `AppModuleTest` names the Repository and the two use cases of the session.
    testImplementation(projects.domain.session)
    testImplementation(projects.core.testing)
    testImplementation(libs.konsist)
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.mockk)

    androidTestImplementation(projects.core.uitesting)
    // `VnDetailsFlowTest` logs out with `LogOutUseCase`.
    androidTestImplementation(projects.domain.session)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    // The instrumented tests replace the `OkHttpClient` of the VNDB client.
    androidTestImplementation(libs.okhttp)
}
