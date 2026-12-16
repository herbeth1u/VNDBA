package org.vndba.core.logging

/**
 * One backend that receives the errors that `AppErrorReporter` reports: the telemetry SDK is one, and any number of
 * others can be bound next to it. A backend is not an [ErrorReporter]: only `AppErrorReporter` is, so that a backend
 * can never be bound in its place (ADR 0020).
 *
 * `reload()` is not here yet: it arrives with the telemetry lot that needs it.
 */
interface Analytics {
    /**
     * Receives [throwable]. A backend that sends data reads the consent itself. Never throws: a failure of a backend
     * must not become a second failure for the caller. A `CancellationException` never reaches this function.
     */
    suspend fun capture(throwable: Throwable)
}
