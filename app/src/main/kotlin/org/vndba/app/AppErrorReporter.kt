package org.vndba.app

import android.util.Log
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.Analytics
import org.vndba.core.logging.ErrorReporter

private const val LOG_TAG = "VNDBA"

/**
 * The one [ErrorReporter] of the app. Every class reports through the interface; the backends that receive an error
 * are chosen here, so that adding one changes no caller.
 *
 * A debug build logs the error locally with `Log.e`: it is not telemetry and does not depend on the consent. Every
 * [Analytics] backend that is bound then receives the error, and reads the consent itself. With no backend bound
 * (before T3) nothing else happens.
 */
class AppErrorReporter(
    private val appInfo: AppInfo,
    private val analytics: List<Analytics>,
) : ErrorReporter {
    override suspend fun capture(throwable: Throwable) {
        if (appInfo.isDebug) Log.e(LOG_TAG, "Reported error", throwable)
        analytics.forEach { it.capture(throwable) }
    }
}
