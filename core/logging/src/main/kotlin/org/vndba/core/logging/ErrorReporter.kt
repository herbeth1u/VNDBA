package org.vndba.core.logging

/**
 * Where a failure is reported. Every class of the app that reports an error holds an [ErrorReporter] and nothing
 * more: which backends receive the error (a local log in a debug build, the telemetry SDK with the consent) is decided
 * behind the one implementation that `:app` binds (ADR 0020).
 *
 * `reload()` is not here yet: it arrives with the telemetry lot that needs it.
 */
interface ErrorReporter {
    /**
     * Reports [throwable]. Never throws: a failure of the reporter itself must not become a second failure for the
     * caller. A `CancellationException` is not an error to report and never reaches this function.
     */
    suspend fun capture(throwable: Throwable)
}
