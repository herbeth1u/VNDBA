package org.vndba.data.stats

import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.stats.remote.StatsDto

class StatsDecodingTest {
    @Test
    fun decodesTheSevenCounters() {
        val dto = NetworkJson.decodeFromString<StatsDto>(fixture("real-stats.json"))

        assertEquals(
            listOf(true, true, true, true, true, true, true),
            listOf(dto.vn, dto.chars, dto.producers, dto.releases, dto.staff, dto.tags, dto.traits).map {
                it != null && it > 0
            },
        )
    }

    @Test
    fun aMissingCounterIsNull() {
        val dto = NetworkJson.decodeFromString<StatsDto>(fixture("edge-stats-missing-counter.json"))

        assertNull(dto.vn)
        assertEquals(StatsDto(vn = null, chars = 1, producers = 2, releases = 3, staff = 4, tags = 5, traits = 6), dto)
    }
}
