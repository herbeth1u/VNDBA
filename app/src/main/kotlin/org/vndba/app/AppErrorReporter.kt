package org.vndba.app

import org.vndba.core.logging.ErrorReporter

/**
 * The one [ErrorReporter] that `:app` binds. Every class of the app reports through the interface; the backends that
 * receive an error are chosen here, so that adding one (the telemetry SDK, behind the consent) changes only this class.
 *
 * Today the only backend is the local log of a debug build, which is not telemetry and does not depend on the consent.
 * [logLocally] is a parameter because `android.util.Log` is not available on the JVM.
 */
class AppErrorReporter(
    private val isDebug: Boolean,
    private val logLocally: (Throwable) -> Unit,
) : ErrorReporter {
    override suspend fun capture(throwable: Throwable) {
        if (isDebug) logLocally(throwable)
    }
}
