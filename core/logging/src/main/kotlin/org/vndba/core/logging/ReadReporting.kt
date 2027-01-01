package org.vndba.core.logging

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import java.util.concurrent.atomic.AtomicReference

/** For a flow that is only read again when its collection starts again. */
private val NoRetry: StateFlow<Int> = MutableStateFlow(0)

/**
 * Turns an exception of the source into a value, so that the state built from this flow can show it (ARCH-STATE-25).
 * Without this, the exception ends the coroutine of `stateIn`: the state keeps its last value, often `Loading`, and
 * nothing collects the source again.
 *
 * The failure is reported to [errorReporter], then the source is collected again when [retries] changes, or when the
 * collection of this flow starts again. A change of [retries] does nothing while the source works.
 *
 * The last value survives a stop of the collection. A flow returned by this function is therefore for one collector.
 */
fun <T : Any> Flow<T>.readReporting(
    errorReporter: ErrorReporter,
    retries: StateFlow<Int> = NoRetry,
): Flow<ReadResult<T>> {
    val last = AtomicReference<T?>(null)
    return map { value ->
        last.set(value)
        ReadResult(value, failure = null)
    }.retryWhen { cause, _ ->
        if (cause !is Exception || cause is CancellationException) return@retryWhen false
        // Read before the failure is shown, so that a retry asked at once is not missed.
        val seen = retries.value
        errorReporter.capture(cause)
        emit(ReadResult(last.get(), cause))
        retries.first { it != seen }
        true
    }
}

/**
 * The same for a source that has a [default]: after a failure, the flow gives the last value, or [default] without one.
 * The user does not see the failure, so this is only for a value that the screen can do without.
 */
fun <T : Any> Flow<T>.orDefaultReporting(
    errorReporter: ErrorReporter,
    default: T,
    retries: StateFlow<Int> = NoRetry,
): Flow<T> = readReporting(errorReporter, retries).map { it.value ?: default }
