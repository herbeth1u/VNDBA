package org.vndba.core.network

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class TokenBucketTest {
    private val interval = 1600.milliseconds

    private fun TestScope.bucket(
        capacity: Int = 10,
        initialTokens: Int = capacity,
    ) = TokenBucket(capacity, interval, testScheduler.timeSource, initialTokens)

    @Test
    fun startsFullAndReturnsTenCallsWithoutWaiting() =
        runTest {
            val bucket = bucket()
            repeat(10) { bucket.acquire() }
            assertEquals(0L, currentTime)
        }

    @Test
    fun theEleventhCallWaitsOneInterval() =
        runTest {
            val bucket = bucket()
            repeat(11) { bucket.acquire() }
            assertEquals(1600L, currentTime)
        }

    @Test
    fun theSeventeenthCallReturnsAt11200Milliseconds() =
        runTest {
            val bucket = bucket()
            repeat(17) { bucket.acquire() }
            assertEquals(11_200L, currentTime)
        }

    @Test
    fun waitersAreServedInTheOrderOfTheirCalls() =
        runTest {
            val bucket = bucket(capacity = 1, initialTokens = 0)
            val served = mutableListOf<Pair<Int, Long>>()
            repeat(3) { index ->
                launch {
                    bucket.acquire()
                    served += index to currentTime
                }
            }
            runCurrent()
            testScheduler.advanceUntilIdle()
            assertEquals(listOf(0 to 1600L, 1 to 3200L, 2 to 4800L), served)
        }

    @Test
    fun refillIsCappedAtCapacityAfterALongPause() =
        runTest {
            val bucket = bucket(initialTokens = 0)
            testScheduler.advanceTimeBy(365.days)
            testScheduler.runCurrent()
            val before = currentTime
            repeat(10) { bucket.acquire() }
            assertEquals(before, currentTime)
            bucket.acquire()
            assertEquals(before + 1600L, currentTime)
        }

    /** The most sends in any window of [window] that starts at a send. */
    private fun mostSendsInAWindow(
        sends: List<Long>,
        window: Duration,
    ): Int = sends.maxOf { start -> sends.count { it >= start && it <= start + window.inWholeMilliseconds } }

    private suspend fun TestScope.sendTimes(
        bucket: TokenBucket,
        calls: Int,
    ): List<Long> = List(calls) { bucket.acquire().let { currentTime } }

    @Test
    fun neverExceedsTheLimitInAnyWindow() =
        runTest {
            val sends = sendTimes(bucket(), 400)
            assertEquals(197, mostSendsInAWindow(sends, 300.seconds))
            // 10 sends at the start, then one every 1,600 ms: the 400th is sent at 390 * 1.6 s.
            assertEquals(624_000L, sends.last())
        }

    @Test
    fun theBoundHoldsForOtherCapacities() =
        runTest {
            listOf(1, 3, 50).forEach { capacity ->
                val sends = sendTimes(TokenBucket(capacity, interval, testScheduler.timeSource), 400)
                // `capacity` sends at the start plus 187 whole refills of 1,600 ms in 300 s.
                assertEquals("capacity $capacity", capacity + 187, mostSendsInAWindow(sends, 300.seconds))
            }
        }

    @Test
    fun aCancelledWaiterGivesItsTokenBack() =
        runTest {
            val bucket = bucket(capacity = 1, initialTokens = 0)
            val served = mutableMapOf<String, Long>()
            val first = launch { bucket.acquire().also { served["first"] = currentTime } }
            launch { bucket.acquire().also { served["second"] = currentTime } }
            runCurrent()
            first.cancel()
            runCurrent()
            launch { bucket.acquire().also { served["third"] = currentTime } }
            testScheduler.advanceUntilIdle()
            assertTrue("the cancelled waiter is never served", "first" !in served)
            // The second waiter keeps its wait; the new call takes the refunded slot instead of waiting 4,800 ms.
            assertEquals(3200L, served["second"])
            assertEquals(3200L, served["third"])
        }

    @Test
    fun drainEmptiesTheBucketAndKeepsADebt() =
        runTest {
            val full = bucket()
            full.drain()
            full.acquire()
            assertEquals(1600L, currentTime)

            // An empty bucket with one waiter already owes 1,600 ms: `drain` keeps that debt instead of resetting it.
            val start = currentTime
            val empty = bucket(initialTokens = 0)
            val served = mutableMapOf<String, Long>()
            launch { empty.acquire().also { served["first"] = currentTime - start } }
            runCurrent()
            empty.drain()
            launch { empty.acquire().also { served["second"] = currentTime - start } }
            testScheduler.advanceUntilIdle()
            assertEquals(mapOf("first" to 1600L, "second" to 3200L), served)
        }

    @Test
    fun drainNeverSuspends() {
        // A plain function: it compiles and runs outside any coroutine.
        TokenBucket(10, interval).drain()
    }

    @Test
    fun constructorRejectsInvalidParameters() {
        listOf(0, -1).forEach { capacity -> assertRejected { TokenBucket(capacity, interval) } }
        listOf(Duration.ZERO, (-1).seconds).forEach { assertRejected { TokenBucket(1, it) } }
        listOf(-1, 11).forEach { assertRejected { TokenBucket(10, interval, initialTokens = it) } }
        TokenBucket(1, interval)
        TokenBucket(10, interval, initialTokens = 0)
        TokenBucket(10, interval, initialTokens = 10)
    }

    private fun assertRejected(block: () -> Unit) {
        try {
            block()
            fail("IllegalArgumentException expected")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message, !expected.message.isNullOrBlank())
        }
    }
}
