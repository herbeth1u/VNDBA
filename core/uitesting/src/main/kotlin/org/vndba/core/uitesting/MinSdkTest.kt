package org.vndba.core.uitesting

/**
 * An instrumented test that also runs on the `minSdk` in CI, on a class for all its tests or on one test (QUAL-10).
 * The filter of `.github/workflows/instrumented-tests.yml` names it, and the test runner reads it at run time.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class MinSdkTest
