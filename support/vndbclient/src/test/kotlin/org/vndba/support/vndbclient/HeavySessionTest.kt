package org.vndba.support.vndbclient

import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.testing.jsonResponse
import java.util.concurrent.CopyOnWriteArrayList

/**
 * The rate limit on the virtual clock (`L2-I2`, `API-CLI-2`). Every figure is deterministic: the bucket holds 10 tokens
 * and gains one every 1,600 ms.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HeavySessionTest {
    private val windowMillis = 300_000L
    private val query = vnQuery(SAMPLE_FIELDS)

    /** The virtual time, in milliseconds, of every request that reached the engine. */
    private class Session(
        val api: VndbApi,
        val times: CopyOnWriteArrayList<Long>,
    )

    private fun TestScope.session(handler: io.ktor.client.engine.mock.MockRequestHandleScope.(Int) -> io.ktor.client.request.HttpResponseData): Session {
        val times = CopyOnWriteArrayList<Long>()
        val t =
            testApi(timeSource = testScheduler.timeSource) {
                val index = times.size
                times += testScheduler.currentTime
                handler(index)
            }
        return Session(t.api, times)
    }

    /** The most requests sent in any window of 300 seconds (half-open, starting at a request). */
    private fun maxInAWindow(times: List<Long>): Int {
        val sorted = times.sorted()
        var best = 0
        var end = 0
        for (start in sorted.indices) {
            while (end < sorted.size && sorted[end] < sorted[start] + windowMillis) end++
            best = maxOf(best, end - start)
        }
        return best
    }

    @Test
    fun fourHundredRequestsStayUnderTheLimit() =
        runTest {
            val s = session { jsonResponse(EMPTY_PAGE) }
            repeat(400) { s.api.query<JsonObject>(query) }
            assertEquals(400, s.times.size)
            assertEquals(197, maxInAWindow(s.times))
            assertEquals(624_000L, s.times.last())
        }

    @Test
    fun oneHundredFiftyConcurrentRequestsFinishAt224Seconds() =
        runTest {
            val s = session { jsonResponse(EMPTY_PAGE) }
            coroutineScope {
                (1..150).map { async { s.api.query<JsonObject>(query) } }.awaitAll()
            }
            assertEquals(150, s.times.size)
            assertEquals(224_000L, currentTime)
            assertEquals(224_000L, s.times.max())
        }

    @Test
    fun firstSynchronisationOf527EntriesNeedsNoWait() =
        runTest {
            val s =
                session { index ->
                    when (index) {
                        0 -> jsonResponse("""{"id":"u0","username":"fixture-user","permissions":[]}""")
                        1 -> jsonResponse("""{"labels":[]}""")
                        else -> jsonResponse("""{"results":[],"more":${index < 7}}""")
                    }
                }
            s.api.get<JsonObject>("/authinfo", auth = VndbAuth.Token("abc"))
            s.api.get<JsonObject>("/ulist_labels", mapOf("fields" to "count"), VndbAuth.Token("abc"))
            val pages = s.api.pages<JsonObject>(ulistQuery(SAMPLE_FIELDS, results = 100), VndbAuth.Token("abc")).toList()
            assertEquals(6, pages.size)
            assertEquals(8, s.times.size)
            assertEquals(0L, currentTime)
        }

    @Test
    fun seventeenRequestsTake11200Milliseconds() =
        runTest {
            val s = session { jsonResponse(EMPTY_PAGE) }
            repeat(17) { s.api.query<JsonObject>(query) }
            assertEquals(11_200L, currentTime)
            assertEquals(11_200L, s.times.last())
        }

    @Test
    fun aBurstOf429sNeverBreaksTheWindow() =
        runTest {
            // Every logical request is answered 429 once (no `Retry-After`), then 200.
            val s = session { index -> if (index % 2 == 0) respond("", HttpStatusCode.TooManyRequests) else jsonResponse(EMPTY_PAGE) }
            repeat(200) { s.api.query<JsonObject>(query) }
            assertEquals(400, s.times.size)
            val widest = maxInAWindow(s.times)
            assertTrue("$widest requests in a window of 300 s", widest <= 197)
        }
}
