package org.vndba.data.stats

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.core.testing.fixture
import org.vndba.core.testing.jsonResponse
import org.vndba.data.stats.model.Stats
import org.vndba.support.vndbtesting.FakeVndbServer

class StatsRepositoryTest : KoinTest {
    private val server = FakeVndbServer()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(statsDataModule)
            modules(server.module)
        }

    private val repository: StatsRepository by inject()

    @Test
    fun mapsTheSevenCounters() =
        runTest {
            val body = """{"vn":1,"chars":2,"producers":3,"releases":4,"staff":5,"tags":6,"traits":7}"""
            server.answer = { jsonResponse(body) }

            assertEquals(Stats(1, 2, 3, 4, 5, 6, 7), repository.fetchStats())
        }

    @Test
    fun aMissingCounterStaysNull() =
        runTest {
            server.answer = { jsonResponse(fixture("edge-stats-missing-counter.json")) }

            val stats = repository.fetchStats()

            assertNull(stats.vn)
            assertEquals(1, stats.chars)
        }
}
