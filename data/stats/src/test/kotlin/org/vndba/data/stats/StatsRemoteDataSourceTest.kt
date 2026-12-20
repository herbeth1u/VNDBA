package org.vndba.data.stats

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.data.stats.remote.StatsRemoteDataSource

class StatsRemoteDataSourceTest {
    @Test
    fun getsStatsWithoutAToken() =
        runTest {
            val test = testApi { jsonResponse(fixture("real-stats.json")) }

            val dto = StatsRemoteDataSource(test.api).fetchStats()

            assertEquals(true, (dto.vn ?: 0) > 0)
            val request = test.requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/kana/stats", request.url.encodedPath)
            assertNull(request.headers[HttpHeaders.Authorization])
        }
}
