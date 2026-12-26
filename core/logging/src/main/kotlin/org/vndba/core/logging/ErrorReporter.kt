package org.vndba.core.logging

/**
 * Where a failure is reported. Every class of the app that reports an error holds an [ErrorReporter] and nothing
 * more: which [Analytics] backends receive the error, and whether it is also logged locally, is decided behind the one
 * implementation that `:app` binds (ADR 0020).
 */
interface ErrorReporter {
    /**
     * Reports [throwable]. Never throws: a failure of the reporter itself must not become a second failure for the
     * caller. A `CancellationException` is not an error to report and never reaches this function.
     *
     * Every implementation ignores an [ExpectedFailure], so a caller gives any failure that it catches and does not
     * test the marker (`ARCH-STATE-20`).
     */
    suspend fun capture(throwable: Throwable)

    /**
     * Makes every backend follow the stored consent: started when it is granted, stopped otherwise. Idempotent.
     */
    suspend fun reload()
}
