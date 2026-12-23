package org.vndba.data.stats

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.data.stats.remote.StatsRemoteDataSource
import org.vndba.support.vndbtesting.liveVndbModule

/** Runs against the real API, only by `./gradlew contractTest` (`API-TEST-3`). No token needed. */
class StatsContractTest : KoinTest {
    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(statsDataModule)
            modules(liveVndbModule())
        }

    private val remote: StatsRemoteDataSource by inject()

    @Test
    fun statsStillDecodesAndHasSevenPositiveCounters() =
        runBlocking {
            val dto = remote.fetchStats()

            val counters = listOf(dto.vn, dto.chars, dto.producers, dto.releases, dto.staff, dto.tags, dto.traits)
            assertTrue("every counter is present and positive: $counters", counters.all { it != null && it > 0 })
        }
}
