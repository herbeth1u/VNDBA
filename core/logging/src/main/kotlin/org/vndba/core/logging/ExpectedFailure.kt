package org.vndba.core.logging

/**
 * Marks a failure that is a normal outcome of an operation (no connection, an expired token, a rate limit, a server
 * error). An [ErrorReporter] implementation never reports it (`ARCH-STATE-20`).
 */
interface ExpectedFailure
