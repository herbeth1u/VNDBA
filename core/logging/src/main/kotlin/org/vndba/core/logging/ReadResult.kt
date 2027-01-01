package org.vndba.core.logging

/**
 * What a source has given (ARCH-STATE-25). [value] is its last value, kept after a failure, or null when it has never
 * given one. [failure] is null while the source works. Before the first [ReadResult], the source has not answered.
 */
data class ReadResult<out T : Any>(
    val value: T?,
    val failure: Exception?,
)
