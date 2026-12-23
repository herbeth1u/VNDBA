package org.vndba.data.vnlist.remote

import io.ktor.client.engine.mock.MockEngine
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
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.data.vnlist.TEST_TOKEN
import org.vndba.data.vnlist.bodyJson
import org.vndba.data.vnlist.fakeVndbModule
import org.vndba.data.vnlist.fixture
import org.vndba.data.vnlist.jsonResponse
import org.vndba.data.vnlist.vnListDataModule
import org.vndba.support.vndbmodel.VnId

class VnListRemoteDataSourceTest : KoinTest {
    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(vnListDataModule)
            modules(fakeVndbModule { request -> answerTo(request) })
        }

    private val remote: VnListRemoteDataSource by inject()
    private val engine: MockEngine by inject()
    private val requests: List<HttpRequestData> get() = engine.requestHistory

    private val lastPage = """{"results":[],"more":false}"""

    /** Answers the labels to the `GET`, the first page with the fixture and every later page with [lastPage]. */
    private fun MockRequestHandleScope.answerTo(request: HttpRequestData): HttpResponseData {
        if (request.method == HttpMethod.Get) return jsonResponse(fixture("edge-ulist-labels.json"))
        val page =
            request
                .bodyJson()
                .jsonObject
                .getValue("page")
                .jsonPrimitive.int
        return jsonResponse(if (page == 1) fixture("edge-ulist-page.json") else lastPage)
    }

    private fun expected(
        fields: String,
        sort: String,
        reverse: Boolean,
        page: Int,
        filters: String = "[]",
    ) = Json.parseToJsonElement(
        """{"filters":$filters,"fields":"$fields","sort":"$sort","reverse":$reverse,"results":100,"page":$page}""",
    )

    @Test
    fun fetchLabelsSendsFieldsCount() =
        runTest {
            val labels = remote.fetchLabels(TEST_TOKEN)

            val request = requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/kana/ulist_labels", request.url.encodedPath)
            assertEquals("count", request.url.parameters["fields"])
            assertEquals(3, labels.labels.size)
        }

    @Test
    fun entriesAfterAsksForTheIdsThatFollow() =
        runTest {
            val first = remote.entriesAfter(TEST_TOKEN, after = null)
            remote.entriesAfter(TEST_TOKEN, after = VnId(123))

            assertEquals(5, first.results.size)
            assertTrue(first.more)
            assertEquals(listOf(HttpMethod.Post, HttpMethod.Post), requests.map { it.method })
            assertEquals(listOf("/kana/ulist", "/kana/ulist"), requests.map { it.url.encodedPath })
            assertEquals(
                listOf(
                    expected(LIST_CARD.value, "id", reverse = false, page = 1),
                    expected(LIST_CARD.value, "id", reverse = false, page = 1, filters = """["id",">","v123"]"""),
                ),
                requests.map { it.bodyJson() },
            )
        }

    @Test
    fun recentEntryPagesSortsByLastmodDescending() =
        runTest {
            val pages = remote.recentEntryPages(TEST_TOKEN).toList()

            assertEquals(listOf(true, false), pages.map { it.more })

            assertEquals(
                listOf(
                    expected(LIST_CARD.value, "lastmod", reverse = true, page = 1),
                    expected(LIST_CARD.value, "lastmod", reverse = true, page = 2),
                ),
                requests.map { it.bodyJson() },
            )
        }

    @Test
    fun everyCallCarriesTheToken() =
        runTest {
            remote.fetchLabels(TEST_TOKEN)
            remote.entriesAfter(TEST_TOKEN, after = null)
            remote.recentEntryPages(TEST_TOKEN).toList()

            assertTrue(requests.isNotEmpty())
            requests.forEach {
                assertEquals("Token $TEST_TOKEN", it.headers[HttpHeaders.Authorization])
            }
        }

    @Test
    fun noCallUsesCount() =
        runTest {
            remote.entriesAfter(TEST_TOKEN, after = null)
            remote.recentEntryPages(TEST_TOKEN).toList()

            // `count` on `/ulist` fails with a 400 (`API-PIT-22`): no body has such a member.
            requests.forEach {
                assertFalse(it.bodyJson().jsonObject.containsKey("count"))
            }
        }

    @Test
    fun theFlowIsCold() =
        runTest {
            val pages = remote.recentEntryPages(TEST_TOKEN)

            assertTrue("no request before the flow is collected", requests.isEmpty())
            pages.toList()
            assertEquals(2, requests.size)
        }

    @Test
    fun aBlankTokenIsRejectedBeforeAnyRequest() =
        runTest {
            val failures =
                listOf(
                    runCatching { remote.fetchLabels(" ") }.exceptionOrNull(),
                    runCatching { remote.entriesAfter(" ", after = null) }.exceptionOrNull(),
                    runCatching { remote.recentEntryPages(" ") }.exceptionOrNull(),
                )

            assertTrue(failures.all { it is IllegalArgumentException })
            assertTrue(requests.isEmpty())
        }
}
