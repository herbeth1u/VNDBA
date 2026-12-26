package org.vndba.app

import android.util.Log
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.Analytics
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.ExpectedFailure
import java.util.Collections
import java.util.WeakHashMap

private const val LOG_TAG = "VNDBA"

/**
 * The one [ErrorReporter] of the app. Every class reports through the interface; the backends that receive an error
 * are chosen here, so that adding one changes no caller.
 *
 * An [ExpectedFailure] is never reported, and a failure instance is reported once (`ARCH-STATE-20`, ADR 0023): a class
 * that already reported it and the last net that gets it again both end up here, and the second call is ignored. A
 * wrapper that holds a failure as its cause is another instance and is reported on its own. The instances are held
 * weakly, so the set never keeps a failure alive. No exception type of the app overrides `equals` or `hashCode`.
 *
 * A debug build logs the error locally with `Log.e` and goes no further: no [Analytics] backend receives it, so that
 * debugging does not spend the telemetry quota. The local log is not telemetry and does not depend on the consent.
 * Any other build gives the error to every [Analytics] backend that is bound, and each reads the consent itself. With
 * no backend bound nothing happens.
 */
class AppErrorReporter(
    private val appInfo: AppInfo,
    private val analytics: List<Analytics>,
) : ErrorReporter {
    private val captured: MutableSet<Throwable> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

    override suspend fun capture(throwable: Throwable) {
        if (throwable is ExpectedFailure || !captured.add(throwable)) return
        if (appInfo.isDebug) {
            Log.e(LOG_TAG, "Reported error", throwable)
        } else {
            analytics.forEach { it.capture(throwable) }
        }
    }

    /** In a debug build too: a backend is needed there to read the remote configuration. */
    override suspend fun reload() {
        analytics.forEach { it.reload() }
    }
}
