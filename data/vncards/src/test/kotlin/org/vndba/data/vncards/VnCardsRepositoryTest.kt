package org.vndba.data.vncards

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkException
import org.vndba.data.vncards.remote.VnCardsRemoteDataSource
import org.vndba.support.vndbmodel.ReleasedFilterValue
import org.vndba.support.vndbmodel.VnId

class VnCardsRepositoryTest {
    private fun repository(test: TestApi) = VnCardsRepository(VnCardsRemoteDataSource(test.api))

    @Test
    fun everyFunctionMapsItsPage() =
        runTest {
            val test = testApi { jsonResponse(fixture("edge-card-states.json")) }
            val repository = repository(test)

            val pages =
                listOf(
                    repository.search("card"),
                    repository.top(),
                    repository.mostVoted(),
                    repository.newlyAdded(),
                    repository.newlyReleased(ReleasedFilterValue.Today),
                )

            assertEquals(5, test.requests.size)
            pages.forEach { page ->
                assertEquals(listOf(1, 2, 3, 4, 5).map { VnId(it) }, page.items.map { it.id })
            }
        }

    @Test
    fun moreBecomesHasMore() =
        runTest {
            val more = testApi { jsonResponse(fixture("real-top.json")) }
            val last = testApi { jsonResponse(fixture("edge-card-states.json")) }

            assertTrue(repository(more).top().hasMore)
            assertFalse(repository(last).top().hasMore)
        }

    @Test
    fun anErrorOfTheDataSourceIsRethrownUnchanged() =
        runTest {
            val test = testApi { jsonResponse("{}", HttpStatusCode.ServiceUnavailable) }

            val failure = runCatching { repository(test).top() }.exceptionOrNull()

            assertTrue("expected Server, got $failure", failure is NetworkException.Server)
            assertEquals(503, (failure as NetworkException.Server).status)
            assertEquals("POST /vn", failure.endpoint)
        }
}
