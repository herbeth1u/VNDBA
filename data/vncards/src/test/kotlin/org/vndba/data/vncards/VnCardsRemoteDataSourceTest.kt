package org.vndba.data.vncards

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.core.testing.bodyJson
import org.vndba.core.testing.fixture
import org.vndba.core.testing.jsonResponse
import org.vndba.data.vncards.remote.RANK_CARD
import org.vndba.data.vncards.remote.VnCardsRemoteDataSource
import org.vndba.support.vndbmodel.ReleasedFilterValue
import org.vndba.support.vndbtesting.FakeVndbServer

class VnCardsRemoteDataSourceTest : KoinTest {
    private val server = FakeVndbServer()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(vnCardsDataModule)
            modules(server.module)
        }

    private val remote: VnCardsRemoteDataSource by inject()

    private fun expected(
        filters: String,
        sort: String,
        reverse: Boolean,
        results: Int,
        page: Int = 1,
    ) = Json.parseToJsonElement(
        """{"filters":$filters,"fields":"${RANK_CARD.value}","sort":"$sort","reverse":$reverse,""" +
            """"results":$results,"page":$page}""",
    )

    private fun answerWithCards() {
        server.answer = { jsonResponse(fixture("edge-card-states.json")) }
    }

    @Test
    fun searchSendsTheDocumentedBody() =
        runTest {
            answerWithCards()

            remote.search("clannad")

            val request = server.requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/kana/vn", request.url.encodedPath)
            assertNull(request.headers[HttpHeaders.Authorization])
            assertEquals(
                expected("""["search","=","clannad"]""", "searchrank", reverse = false, results = 20),
                request.bodyJson(),
            )
        }

    @Test
    fun searchWithBlankTextThrows() =
        runTest {
            answerWithCards()

            val failure = runCatching { remote.search("  ") }.exceptionOrNull()

            assertTrue("expected IllegalArgumentException, got $failure", failure is IllegalArgumentException)
            assertTrue(server.requests.isEmpty())
        }

    @Test
    fun eachRankingSendsTheDocumentedBody() =
        runTest {
            answerWithCards()

            remote.top()
            remote.mostVoted()
            remote.newlyAdded()

            assertEquals(
                listOf(
                    expected("[]", "rating", reverse = true, results = 25),
                    expected("[]", "votecount", reverse = true, results = 25),
                    expected("[]", "id", reverse = true, results = 25),
                ),
                server.requests.map { it.bodyJson() },
            )
        }

    @Test
    fun newlyReleasedWritesADateTodayOrUnknown() =
        runTest {
            answerWithCards()

            remote.newlyReleased(ReleasedFilterValue.OfDate("2026-12-16"))
            remote.newlyReleased(ReleasedFilterValue.Today)
            remote.newlyReleased(ReleasedFilterValue.Unknown)

            assertEquals(
                listOf("2026-12-16", "today", "unknown").map {
                    expected("""["released","<=","$it"]""", "released", reverse = true, results = 25)
                },
                server.requests.map { it.bodyJson() },
            )
        }

    @Test
    fun pageIsPassedThrough() =
        runTest {
            answerWithCards()

            remote.search("clannad", page = 3)
            remote.top(page = 4)

            assertEquals(
                listOf(
                    expected("""["search","=","clannad"]""", "searchrank", reverse = false, results = 20, page = 3),
                    expected("[]", "rating", reverse = true, results = 25, page = 4),
                ),
                server.requests.map { it.bodyJson() },
            )
        }

    @Test
    fun moreIsKept() =
        runTest {
            server.answer = { jsonResponse(fixture("real-top.json")) }

            val page = remote.top()

            assertEquals(3, page.results.size)
            assertTrue(page.more)
        }

    @Test
    fun noRankingSendsAFilterExceptNewlyReleased() =
        runTest {
            answerWithCards()

            remote.top()
            remote.mostVoted()
            remote.newlyAdded()
            remote.newlyReleased(ReleasedFilterValue.Today)

            val filters =
                server.requests.map {
                    it
                        .bodyJson()
                        .toString()
                        .substringAfter("\"filters\":")
                        .take(2)
                }
            assertEquals(listOf("[]", "[]", "[]", "[\""), filters)
        }
}
