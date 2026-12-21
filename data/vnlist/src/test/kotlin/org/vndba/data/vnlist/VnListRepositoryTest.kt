package org.vndba.data.vnlist

import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkException
import org.vndba.data.vnlist.model.UlistLabel
import org.vndba.data.vnlist.remote.VnListRemoteDataSource
import org.vndba.support.vndbmodel.VnId
import java.time.Instant

class VnListRepositoryTest {
    private val lastPage = """{"results":[],"more":false}"""

    private fun MockRequestHandleScope.paged(
        request: HttpRequestData,
        first: String,
    ): HttpResponseData {
        val page =
            request
                .bodyJson()
                .jsonObject
                .getValue("page")
                .jsonPrimitive.int
        return jsonResponse(if (page == 1) first else lastPage)
    }

    private val database = inMemoryListDatabase()

    private fun repository(test: TestApi) =
        VnListRepository(
            VnListRemoteDataSource(test.api),
            VnListDatabaseDataSource(database.vnListDao()),
            TestAppDispatchers(Dispatchers.Unconfined),
        )

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun refreshLabelsSavesTheLabelsOfTheAccount() =
        runTest {
            val test = testApi { jsonResponse(fixture("edge-ulist-labels.json")) }
            val repository = repository(test)

            repository.refreshLabels(TEST_TOKEN)

            assertEquals(listOf(0, 1, 10), repository.observeLabels().first().map { it.id })
            assertEquals(1, test.requests.size)
        }

    @Test
    fun refreshLabelsSavesNothingOnAnError() =
        runTest {
            val test = testApi { jsonResponse("{}", HttpStatusCode.ServiceUnavailable) }
            val repository = repository(test)

            val failure = runCatching { repository.refreshLabels(TEST_TOKEN) }.exceptionOrNull()

            assertTrue("expected Server, got $failure", failure is NetworkException.Server)
            assertTrue(repository.observeLabels().first().isEmpty())
        }

    @Test
    fun refreshAllEntriesSavesEveryPage() =
        runTest {
            val test = testApi { request -> paged(request, fixture("edge-ulist-page.json")) }
            val repository = repository(test)

            repository.refreshAllEntries(TEST_TOKEN)

            assertEquals(listOf(1, 2, 3, 4, 5).map { VnId(it) }, repository.entryIds().sortedBy { it.number })
            assertEquals(2, test.requests.size)
        }

    @Test
    fun refreshAllEntriesKeepsThePagesSavedBeforeAnError() =
        runTest {
            val test =
                testApi { request ->
                    val page =
                        request
                            .bodyJson()
                            .jsonObject
                            .getValue("page")
                            .jsonPrimitive.int
                    if (page == 1) {
                        jsonResponse(fixture("edge-ulist-page.json"))
                    } else {
                        jsonResponse("{}", HttpStatusCode.ServiceUnavailable)
                    }
                }
            val repository = repository(test)

            val failure = runCatching { repository.refreshAllEntries(TEST_TOKEN) }.exceptionOrNull()

            assertTrue("expected Server, got $failure", failure is NetworkException.Server)
            assertEquals(5, repository.entryCount())
        }

    @Test
    fun entryPagesMapEveryPageInOrderAndKeepMore() =
        runTest {
            val test = testApi { request -> paged(request, fixture("edge-ulist-page.json")) }

            val pages = repository(test).entryPages(TEST_TOKEN).toList()

            assertEquals(2, pages.size)
            assertEquals(listOf(1, 2, 3, 4, 5).map { VnId(it) }, pages[0].items.map { it.id })
            assertTrue(pages[0].hasMore)
            assertTrue(pages[1].items.isEmpty())
            assertFalse(pages[1].hasMore)
            assertEquals(Instant.ofEpochSecond(1_700_000_100), pages[0].items.first().lastmod)
        }

    @Test
    fun recentAndSweepPagesMapToTheirModels() =
        runTest {
            val recent = testApi { jsonResponse(fixture("edge-ulist-page.json").replace("\"more\":true", "\"more\":false")) }
            val sweep = testApi { jsonResponse(fixture("edge-ulist-sweep-page.json")) }

            val recentPage = repository(recent).recentEntryPages(TEST_TOKEN).toList().single()
            val sweepPage = repository(sweep).sweepPages(TEST_TOKEN).toList().single()

            assertEquals(5, recentPage.items.size)
            assertEquals(
                "Card One",
                recentPage.items
                    .first()
                    .vn.title,
            )
            assertEquals(listOf(VnId(1), VnId(2)), sweepPage.items.map { it.id })
            assertEquals(Instant.ofEpochSecond(1_700_000_300), sweepPage.items.last().lastmod)
            assertFalse(sweepPage.hasMore)
        }

    @Test
    fun fetchLabelsReturnsTheLabelsAsAList() =
        runTest {
            val test = testApi { jsonResponse(fixture("edge-ulist-labels.json")) }

            val labels = repository(test).fetchLabels(TEST_TOKEN)

            assertEquals(
                listOf(
                    UlistLabel(0, isPrivate = false, label = "No label", count = 2),
                    UlistLabel(1, isPrivate = false, label = "Playing", count = 1),
                    UlistLabel(10, isPrivate = true, label = "Custom A", count = null),
                ),
                labels,
            )
        }

    @Test
    fun theFlowsAreCold() =
        runTest {
            val test = testApi { jsonResponse(fixture("edge-ulist-sweep-page.json")) }
            val repository = repository(test)

            val flows = listOf(repository.entryPages(TEST_TOKEN), repository.recentEntryPages(TEST_TOKEN))
            val sweep = repository.sweepPages(TEST_TOKEN)

            assertTrue(test.requests.isEmpty())
            assertEquals(2, flows.size)
            sweep.toList()
            assertEquals(1, test.requests.size)
        }

    @Test
    fun anErrorOfTheDataSourceIsRethrownUnchanged() =
        runTest {
            val test = testApi { jsonResponse("{}", HttpStatusCode.ServiceUnavailable) }

            val failure = runCatching { repository(test).fetchLabels(TEST_TOKEN) }.exceptionOrNull()
            val pageFailure = runCatching { repository(test).sweepPages(TEST_TOKEN).toList() }.exceptionOrNull()

            assertTrue("expected Server, got $failure", failure is NetworkException.Server)
            assertEquals(503, (failure as NetworkException.Server).status)
            assertEquals("GET /ulist_labels", failure.endpoint)
            assertTrue("expected Server, got $pageFailure", pageFailure is NetworkException.Server)
            assertEquals("POST /ulist", (pageFailure as NetworkException.Server).endpoint)
        }
}
