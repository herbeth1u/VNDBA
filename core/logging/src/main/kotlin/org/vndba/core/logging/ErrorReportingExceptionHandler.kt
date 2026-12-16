package org.vndba.core.logging

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The [CoroutineExceptionHandler] of the app (ARCH-STATE-19): an exception that no coroutine caught is reported to
 * [errorReporter] and does not crash the app. A handler cannot suspend, so the report is launched in [reportScope],
 * which gives it its dispatcher (ARCH-STATE-18); a scope that is already cancelled drops the report.
 *
 * It is the last net, not a way to ignore errors: the coroutine that failed is over, so a flow that fails in a
 * `stateIn` stops updating its state. Code still catches the errors it can handle.
 */
fun errorReportingExceptionHandler(
    errorReporter: ErrorReporter,
    reportScope: CoroutineScope,
): CoroutineExceptionHandler =
    CoroutineExceptionHandler { _, throwable ->
        reportScope.launch { errorReporter.capture(throwable) }
    }
