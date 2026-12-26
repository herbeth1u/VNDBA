package org.vndba.core.logging.scrub

import kotlin.random.Random

/**
 * The volume guard of the non-fatal errors (`TEL-12`). Thread-safe. The count starts at 0 with the instance and never
 * goes down.
 */
class PhThrottle {
    private var accepted = 0

    /**
     * True when the error can be sent. A [fatal] one always can, and is not counted. Another one is kept when [random]
     * is below [sampleRate], from 0.0 to 1.0, and while fewer than [maxPerProcess] were accepted. A [sampleRate] that
     * is not a number counts as 0.0.
     */
    @Synchronized
    fun allow(
        fatal: Boolean,
        sampleRate: Double,
        maxPerProcess: Int,
        random: Double = Random.nextDouble(),
    ): Boolean {
        if (fatal) return true
        val rate = if (sampleRate.isNaN()) 0.0 else sampleRate.coerceIn(0.0, 1.0)
        val allowed = random < rate && accepted < maxPerProcess
        if (allowed) accepted++
        return allowed
    }
}
