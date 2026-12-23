package org.vndba.data.stats

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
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
import org.vndba.data.stats.remote.StatsRemoteDataSource
import org.vndba.support.vndbtesting.FakeVndbServer

class StatsRemoteDataSourceTest : KoinTest {
    private val server = FakeVndbServer()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(statsDataModule)
            modules(server.module)
        }

    private val remote: StatsRemoteDataSource by inject()

    @Test
    fun getsStatsWithoutAToken() =
        runTest {
            server.answer = { jsonResponse(fixture("real-stats.json")) }

            val dto = remote.fetchStats()

            assertEquals(true, (dto.vn ?: 0) > 0)
            val request = server.requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/kana/stats", request.url.encodedPath)
            assertNull(request.headers[HttpHeaders.Authorization])
        }
}
