package org.vndba.app

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach
import org.vndba.core.logging.ErrorReporter

/**
 * The effect of a startup reaction (ARCH-STATE-17): [effect] runs for each value of the flow, and the value goes on
 * downstream only after the effect has completed, so an effect holds the gate of `AppViewModel.uiState` until it
 * returns. An effect must therefore terminate (PROD-7).
 *
 * An effect that throws is reported to [errorReporter] and the flow goes on with the next value, so a failing reaction
 * never reaches the UI. A `CancellationException` is not swallowed: the reaction stops 5 seconds after the UI stops
 * collecting, and an effect that must survive that keeps itself consistent (for example `withContext(NonCancellable)`).
 *
 * Nothing here catches an error of the source flow: a source of the gate is read from a persisted store that always
 * emits its stored value or its default (ARCH-STATE-17).
 */
@Suppress("TooGenericExceptionCaught") // An effect may throw anything, and none of it may reach the UI.
internal fun <T> Flow<T>.onEachReporting(
    errorReporter: ErrorReporter,
    effect: suspend (T) -> Unit,
): Flow<T> =
    onEach { value ->
        try {
            effect(value)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: Exception) {
            errorReporter.capture(failure)
        }
    }
