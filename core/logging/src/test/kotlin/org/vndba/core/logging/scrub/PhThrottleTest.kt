package org.vndba.core.logging.scrub

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PhThrottleTest {
    @Test
    fun theLimitOfTheProcess() {
        val throttle = PhThrottle()
        assertTrue(throttle.allow(fatal = true, sampleRate = 1.0, maxPerProcess = 20))
        repeat(20) { assertTrue("error ${it + 1}", throttle.allow(fatal = false, sampleRate = 1.0, maxPerProcess = 20)) }
        assertFalse(throttle.allow(fatal = false, sampleRate = 1.0, maxPerProcess = 20))
        assertTrue(throttle.allow(fatal = true, sampleRate = 1.0, maxPerProcess = 20))

        val closed = PhThrottle()
        assertFalse(closed.allow(fatal = false, sampleRate = 1.0, maxPerProcess = 0))
        assertTrue(closed.allow(fatal = true, sampleRate = 1.0, maxPerProcess = 0))
    }

    @Test
    fun theSampleRate() {
        fun allow(
            sampleRate: Double,
            random: Double,
        ) = PhThrottle().allow(fatal = false, sampleRate = sampleRate, maxPerProcess = 1, random = random)

        assertTrue(allow(sampleRate = 0.5, random = 0.49))
        assertFalse(allow(sampleRate = 0.5, random = 0.5))
        listOf(0.0, -1.0, Double.NaN).forEach { assertFalse("rate $it", allow(sampleRate = it, random = 0.0)) }
        listOf(1.0, 2.0).forEach { assertTrue("rate $it", allow(sampleRate = it, random = 0.99)) }

        val throttle = PhThrottle()
        assertFalse(throttle.allow(fatal = false, sampleRate = 0.5, maxPerProcess = 1, random = 0.9))
        assertTrue("a refused error is not counted", throttle.allow(fatal = false, sampleRate = 0.5, maxPerProcess = 1, random = 0.1))
        assertFalse(throttle.allow(fatal = false, sampleRate = 0.5, maxPerProcess = 1, random = 0.1))
    }

    @Test
    fun randomSequencesStayWithinTheLimit() {
        val random = Random(20261226)
        repeat(500) { draw ->
            val throttle = PhThrottle()
            val sampleRate = random.nextDouble(-0.5, 1.5)
            val max = random.nextInt(0, 30)
            var accepted = 0
            var kept = 0
            repeat(random.nextInt(0, 100)) {
                val fatal = random.nextInt(4) == 0
                val value = random.nextDouble()
                val allowed = throttle.allow(fatal, sampleRate, max, value)
                if (fatal) {
                    assertTrue("draw $draw: a fatal error always passes", allowed)
                } else {
                    if (value < sampleRate) kept++
                    if (allowed) accepted++
                }
            }
            assertEquals("draw $draw", minOf(kept, max), accepted)
        }
    }
}
