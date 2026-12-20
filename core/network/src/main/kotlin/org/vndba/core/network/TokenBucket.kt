package org.vndba.core.network

import kotlinx.coroutines.delay
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Credit and debt bucket (`API-CLI-2`). One token is worth one [refillInterval]. The balance starts at
 * `initialTokens * refillInterval`, grows with time up to `capacity * refillInterval`, and can be negative: that is
 * the debt, the time the next waiters must wait. In any window of length `W`, at most
 * `capacity + floor(W / refillInterval)` calls of [acquire] return (`L2-I2`).
 *
 * All state is guarded by one `synchronized` block, so no lock is held while a coroutine is suspended.
 */
class TokenBucket(
    val capacity: Int,
    val refillInterval: Duration,
    timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
    initialTokens: Int = capacity,
) {
    init {
        require(capacity >= 1) { "capacity must be at least 1, was $capacity" }
        require(refillInterval > Duration.ZERO) { "refillInterval must be above zero" }
        require(initialTokens in 0..capacity) { "initialTokens must be in 0..$capacity, was $initialTokens" }
    }

    private val lock = Any()
    private val full: Duration = refillInterval * capacity
    private var balance: Duration = refillInterval * initialTokens
    private var mark: TimeMark = timeSource.markNow()

    /**
     * Returns at once while a token is available, and otherwise suspends until its reserved time. Waiters are served
     * in the order of their calls. A cancelled waiter gives its token back and rethrows the cancellation.
     */
    suspend fun acquire() {
        val wait =
            synchronized(lock) {
                refill()
                balance -= refillInterval
                if (balance < Duration.ZERO) -balance else Duration.ZERO
            }
        if (wait == Duration.ZERO) return
        try {
            delay(wait)
        } catch (cancelled: CancellationException) {
            synchronized(lock) { balance = minOf(full, balance + refillInterval) }
            throw cancelled
        }
    }

    /** Removes every available token and keeps a debt that already exists. It never suspends. */
    fun drain() {
        synchronized(lock) {
            refill()
            balance = minOf(balance, Duration.ZERO)
        }
    }

    /** Call only inside `synchronized(lock)`. */
    private fun refill() {
        val elapsed = mark.elapsedNow()
        mark += elapsed
        balance = minOf(full, balance + elapsed)
    }
}
