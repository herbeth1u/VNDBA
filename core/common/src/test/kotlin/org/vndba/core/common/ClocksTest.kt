package org.vndba.core.common

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class ClocksTest {
    private fun clockAt(instant: String): Clock = Clock.fixed(Instant.parse(instant), ZoneOffset.UTC)

    @Test
    fun `the fraction of the second is dropped`() {
        assertEquals(1_800_000_000L, clockAt("2027-01-15T08:00:00.999Z").epochSecond())
    }

    @Test
    fun `a time before the epoch is negative`() {
        assertEquals(-1L, clockAt("1969-12-31T23:59:59Z").epochSecond())
    }
}
