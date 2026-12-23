package org.vndba.data.stats

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.data.stats.remote.StatsRemoteDataSource
import org.vndba.support.vndbtesting.liveApi

/** Runs against the real API, only by `./gradlew contractTest` (`API-TEST-3`). No token needed. */
class StatsContractTest {
    @Test
    fun statsStillDecodesAndHasSevenPositiveCounters() =
        runBlocking {
            val dto = StatsRemoteDataSource(liveApi()).fetchStats()

            val counters = listOf(dto.vn, dto.chars, dto.producers, dto.releases, dto.staff, dto.tags, dto.traits)
            assertTrue("every counter is present and positive: $counters", counters.all { it != null && it > 0 })
        }
}
