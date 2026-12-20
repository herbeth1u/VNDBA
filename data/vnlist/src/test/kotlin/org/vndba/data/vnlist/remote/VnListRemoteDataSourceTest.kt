package org.vndba.data.vnlist.remote

import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.data.vnlist.TEST_TOKEN
import org.vndba.data.vnlist.TestApi
import org.vndba.data.vnlist.bodyJson
import org.vndba.data.vnlist.fixture
import org.vndba.data.vnlist.jsonResponse
import org.vndba.data.vnlist.testApi
import org.vndba.support.vndbmodel.VnId

class VnListRemoteDataSourceTest {
    private val lastPage = """{"results":[],"more":false}"""

    /** Answers the labels to the `GET`, the first page with the fixture and every later page with [lastPage]. */
    private fun MockRequestHandleScope.paged(
        request: HttpRequestData,
        first: String,
    ): HttpResponseData {
        if (request.method == HttpMethod.Get) return jsonResponse(fixture("edge-ulist-labels.json"))
        val page =
            request
                .bodyJson()
                .jsonObject
                .getValue("page")
                .jsonPrimitive.int
        return jsonResponse(if (page == 1) first else lastPage)
    }

    private fun pagedApi(first: String): TestApi = testApi { request -> paged(request, first) }

    private fun expected(
        fields: String,
        sort: String,
        reverse: Boolean,
        page: Int,
    ) = Json.parseToJsonElement(
        """{"filters":[],"fields":"$fields","sort":"$sort","reverse":$reverse,"results":100,"page":$page}""",
    )

    @Test
    fun fetchLabelsSendsFieldsCount() =
        runTest {
            val test = testApi { jsonResponse(fixture("edge-ulist-labels.json")) }

            val labels = VnListRemoteDataSource(test.api).fetchLabels(TEST_TOKEN)

            val request = test.requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/kana/ulist_labels", request.url.encodedPath)
            assertEquals("count", request.url.parameters["fields"])
            assertEquals(3, labels.labels.size)
        }

    @Test
    fun entryPagesSendsTheDocumentedBodyAndFollowsMore() =
        runTest {
            val test = pagedApi(fixture("edge-ulist-page.json"))

            val pages = VnListRemoteDataSource(test.api).entryPages(TEST_TOKEN).toList()

            assertEquals(2, pages.size)
            assertEquals(5, pages[0].results.size)
            assertTrue(pages[0].more)
            assertFalse(pages[1].more)
            assertEquals(listOf(HttpMethod.Post, HttpMethod.Post), test.requests.map { it.method })
            assertEquals(listOf("/kana/ulist", "/kana/ulist"), test.requests.map { it.url.encodedPath })
            assertEquals(
                listOf(
                    expected(LIST_CARD.value, "id", reverse = false, page = 1),
                    expected(LIST_CARD.value, "id", reverse = false, page = 2),
                ),
                test.requests.map { it.bodyJson() },
            )
        }

    @Test
    fun recentEntryPagesSortsByLastmodDescending() =
        runTest {
            val test = pagedApi(fixture("edge-ulist-page.json"))

            VnListRemoteDataSource(test.api).recentEntryPages(TEST_TOKEN).toList()

            assertEquals(
                listOf(
                    expected(LIST_CARD.value, "lastmod", reverse = true, page = 1),
                    expected(LIST_CARD.value, "lastmod", reverse = true, page = 2),
                ),
                test.requests.map { it.bodyJson() },
            )
        }

    @Test
    fun sweepPagesUsesTheSweepSet() =
        runTest {
            val test = testApi { jsonResponse(fixture("edge-ulist-sweep-page.json")) }

            val pages = VnListRemoteDataSource(test.api).sweepPages(TEST_TOKEN).toList()

            assertEquals(1, pages.size)
            assertEquals(listOf(VnId(1), VnId(2)), pages.single().results.map { it.id })
            assertEquals(
                listOf(expected("id,lastmod", "id", reverse = false, page = 1)),
                test.requests.map { it.bodyJson() },
            )
        }

    @Test
    fun everyCallCarriesTheToken() =
        runTest {
            val test = pagedApi(fixture("edge-ulist-page.json"))
            val remote = VnListRemoteDataSource(test.api)

            remote.fetchLabels(TEST_TOKEN)
            remote.entryPages(TEST_TOKEN).toList()
            remote.recentEntryPages(TEST_TOKEN).toList()
            remote.sweepPages(TEST_TOKEN).toList()

            assertTrue(test.requests.isNotEmpty())
            test.requests.forEach {
                assertEquals("Token $TEST_TOKEN", it.headers[HttpHeaders.Authorization])
            }
        }

    @Test
    fun noCallUsesCount() =
        runTest {
            val test = pagedApi(fixture("edge-ulist-page.json"))
            val remote = VnListRemoteDataSource(test.api)

            remote.entryPages(TEST_TOKEN).toList()
            remote.recentEntryPages(TEST_TOKEN).toList()
            remote.sweepPages(TEST_TOKEN).toList()

            // `count` on `/ulist` fails with a 400 (`API-PIT-22`): no body has such a member.
            test.requests.forEach {
                assertFalse(it.bodyJson().jsonObject.containsKey("count"))
            }
        }

    @Test
    fun theFlowsAreCold() =
        runTest {
            val test = pagedApi(fixture("edge-ulist-page.json"))
            val remote = VnListRemoteDataSource(test.api)

            val flows = listOf(remote.entryPages(TEST_TOKEN), remote.recentEntryPages(TEST_TOKEN))
            val sweep = remote.sweepPages(TEST_TOKEN)

            assertTrue("no request before a flow is collected", test.requests.isEmpty())
            flows.first().toList()
            assertEquals(2, test.requests.size)
            sweep.toList()
            assertEquals(4, test.requests.size)
        }

    @Test
    fun aBlankTokenIsRejectedBeforeAnyRequest() =
        runTest {
            val test = pagedApi(fixture("edge-ulist-page.json"))
            val remote = VnListRemoteDataSource(test.api)

            val failures =
                listOf(
                    runCatching { remote.fetchLabels(" ") }.exceptionOrNull(),
                    runCatching { remote.entryPages(" ") }.exceptionOrNull(),
                )

            assertTrue(failures.all { it is IllegalArgumentException })
            assertTrue(test.requests.isEmpty())
        }
}
