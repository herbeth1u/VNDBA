package org.vndba.core.common

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/**
 * The dispatchers of the app, injected so that a test replaces them with a test dispatcher (ARCH-STATE-18). A flow or a
 * coroutine of the app runs on [io] by default; [default] is for work that is CPU-bound and has no blocking call. The
 * main dispatcher is not here: UI state stays on `Dispatchers.Main`, and the tests replace it with
 * `Dispatchers.setMain`.
 */
interface AppDispatchers {
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
}

/** The dispatchers of the running app. */
object DefaultAppDispatchers : AppDispatchers {
    override val io: CoroutineDispatcher = Dispatchers.IO
    override val default: CoroutineDispatcher = Dispatchers.Default
}
