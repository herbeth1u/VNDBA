package org.vndba.core.testing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

/**
 * A database or a file that a test breaks and repairs (ARCH-STATE-25). While it is broken, its flows throw [failure],
 * at once when they are already collected, and before any value when they are collected later.
 */
class BreakableSource(
    val failure: Exception = IllegalStateException("The source is broken"),
) {
    private val broken = MutableStateFlow<Exception?>(null)

    fun breakDown() {
        broken.value = failure
    }

    fun repair() {
        broken.value = null
    }

    fun <T> flowOf(values: Flow<T>): Flow<T> =
        flow {
            broken.value?.let { throw it }
            emitAll(merge(values, broken.filterNotNull().map { throw it }))
        }
}
