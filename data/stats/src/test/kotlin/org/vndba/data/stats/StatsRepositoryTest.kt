package org.vndba.data.stats

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.data.stats.model.Stats
import org.vndba.data.stats.remote.StatsRemoteDataSource

class StatsRepositoryTest {
    private fun repository(test: TestApi) = StatsRepository(StatsRemoteDataSource(test.api))

    @Test
    fun mapsTheSevenCounters() =
        runTest {
            val body = """{"vn":1,"chars":2,"producers":3,"releases":4,"staff":5,"tags":6,"traits":7}"""
            val test = testApi { jsonResponse(body) }

            assertEquals(Stats(1, 2, 3, 4, 5, 6, 7), repository(test).fetchStats())
        }

    @Test
    fun aMissingCounterStaysNull() =
        runTest {
            val test = testApi { jsonResponse(fixture("edge-stats-missing-counter.json")) }

            val stats = repository(test).fetchStats()

            assertNull(stats.vn)
            assertEquals(1, stats.chars)
        }
}
