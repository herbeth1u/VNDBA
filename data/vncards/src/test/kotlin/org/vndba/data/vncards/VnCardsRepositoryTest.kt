package org.vndba.data.vncards

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.core.network.NetworkException
import org.vndba.core.testing.fixture
import org.vndba.core.testing.jsonResponse
import org.vndba.support.vndbmodel.ReleasedFilterValue
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbtesting.FakeVndbServer

class VnCardsRepositoryTest : KoinTest {
    private val server = FakeVndbServer()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(vnCardsDataModule)
            modules(server.module)
        }

    private val repository: VnCardsRepository by inject()

    @Test
    fun everyFunctionMapsItsPage() =
        runTest {
            server.answer = { jsonResponse(fixture("edge-card-states.json")) }

            val pages =
                listOf(
                    repository.search("card"),
                    repository.top(),
                    repository.mostVoted(),
                    repository.newlyAdded(),
                    repository.newlyReleased(ReleasedFilterValue.Today),
                )

            assertEquals(5, server.requests.size)
            pages.forEach { page ->
                assertEquals(listOf(1, 2, 3, 4, 5).map { VnId(it) }, page.items.map { it.id })
            }
        }

    @Test
    fun moreBecomesHasMore() =
        runTest {
            server.answer = { jsonResponse(fixture("real-top.json")) }
            assertTrue(repository.top().hasMore)

            server.answer = { jsonResponse(fixture("edge-card-states.json")) }
            assertFalse(repository.top().hasMore)
        }

    @Test
    fun anErrorOfTheDataSourceIsRethrownUnchanged() =
        runTest {
            server.answer = { jsonResponse("{}", HttpStatusCode.ServiceUnavailable) }

            val failure = runCatching { repository.top() }.exceptionOrNull()

            assertTrue("expected Server, got $failure", failure is NetworkException.Server)
            assertEquals(503, (failure as NetworkException.Server).status)
            assertEquals("POST /vn", failure.endpoint)
        }
}
