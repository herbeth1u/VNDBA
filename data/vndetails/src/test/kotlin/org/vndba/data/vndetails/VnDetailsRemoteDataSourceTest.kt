package org.vndba.data.vndetails

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.core.network.NetworkException
import org.vndba.core.testing.bodyJson
import org.vndba.core.testing.fixture
import org.vndba.core.testing.jsonResponse
import org.vndba.data.vndetails.remote.LINKED_VN
import org.vndba.data.vndetails.remote.LINKED_VN_VOICES
import org.vndba.data.vndetails.remote.VN_DETAILS
import org.vndba.data.vndetails.remote.VN_LINKS
import org.vndba.data.vndetails.remote.VN_RELATIONS
import org.vndba.data.vndetails.remote.VN_SCREENSHOTS
import org.vndba.data.vndetails.remote.VN_STAFF
import org.vndba.data.vndetails.remote.VN_SUMMARY
import org.vndba.data.vndetails.remote.VN_TAGS
import org.vndba.data.vndetails.remote.VnDetailsRemoteDataSource
import org.vndba.support.vndbclient.FieldSet
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbtesting.FakeVndbServer

class VnDetailsRemoteDataSourceTest : KoinTest {
    private val server = FakeVndbServer()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(vnDetailsDataModule)
            modules(server.module)
        }

    private val remote: VnDetailsRemoteDataSource by inject()

    private val v4 = VnId(4)

    private fun expected(
        filters: String,
        fields: FieldSet,
        sort: String,
        results: Int,
        page: Int = 1,
    ) = Json.parseToJsonElement(
        """{"filters":$filters,"fields":"${fields.value}","sort":"$sort","reverse":false,""" +
            """"results":$results,"page":$page}""",
    )

    @Test
    fun fetchDetailsSendsOnePostWithTheSixSets() =
        runTest {
            server.answer = { jsonResponse(fixture("real-vn-v4-details.json")) }

            val details = remote.fetchDetails(v4)

            assertNotNull(details)
            assertEquals(v4, details!!.summary.id)
            val request = server.requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/kana/vn", request.url.encodedPath)
            assertNull(request.headers[HttpHeaders.Authorization])
            assertEquals(expected("""["id","=","v4"]""", VN_DETAILS, "id", results = 1), request.bodyJson())
        }

    @Test
    fun fetchDetailsReturnsNullForAnEmptyResult() =
        runTest {
            server.answer = { jsonResponse("""{"results":[],"more":false}""") }

            assertNull(remote.fetchDetails(VnId(999_999_999)))
            assertEquals(1, server.requests.size)
        }

    @Test
    fun fetchDetailsIsMalformedWhenOnePartCannotBeDecoded() =
        runTest {
            // The summary decodes; the relations part misses its required `title` and `relation`.
            val body = """{"results":[{"id":"v1","title":"T","relations":[{"id":"v2"}]}],"more":false}"""
            server.answer = { jsonResponse(body) }

            val failure = runCatching { remote.fetchDetails(VnId(1)) }.exceptionOrNull()

            assertTrue("expected Malformed, got $failure", failure is NetworkException.Malformed)
            assertEquals("MissingFieldException", (failure as NetworkException.Malformed).reason)
            assertEquals("a Malformed error is reported once", listOf<Throwable>(failure), server.reporter.captured)
        }

    @Test
    fun theRequestsOfTheLinkedVisualNovels() =
        runTest {
            val requests =
                listOf(
                    Triple("""["character","=",["id","=","c17"]]""", LINKED_VN_VOICES, remote.vnsOfCharacter(CharacterId(17))),
                    Triple("""["release","=",["id","=","r17"]]""", LINKED_VN, remote.vnsOfRelease(ReleaseId(17))),
                )
            for ((filters, fields, pages) in requests) {
                val before = server.requests.size
                var calls = 0
                server.answer = { jsonResponse("""{"results":[{"id":"v${++calls}","title":"T"}],"more":${calls == 1}}""") }

                assertEquals(listOf(VnId(1), VnId(2)), pages.toList().flatMap { it.results }.map { it.id })

                val sent = server.requests.drop(before)
                assertEquals(listOf("/kana/vn", "/kana/vn"), sent.map { it.url.encodedPath })
                assertEquals(
                    listOf(1, 2).map { expected(filters, fields, "released", results = 100, page = it) },
                    sent.map { it.bodyJson() },
                )
            }
        }

    @Test
    fun noQuerySelectsVnsOrTagsOfRelatedEntities() {
        val sets = listOf(VN_SUMMARY, VN_TAGS, VN_SCREENSHOTS, VN_STAFF, VN_RELATIONS, VN_LINKS, LINKED_VN_VOICES)

        sets.flatMap { it.value.split(',') }.forEach { name ->
            // `tags` and `vns` are allowed as the first segment (the entity's own); never deeper (`API-CLI-7`).
            val related = name.substringAfter('.', "")
            assertFalse("$name selects the vns or the tags of a related entity", related.startsWithSegment("vns"))
            assertFalse("$name selects the vns or the tags of a related entity", related.startsWithSegment("tags"))
            assertFalse("$name selects the vns or the tags of a related entity", ".vns." in name || ".tags." in name)
        }
    }

    private fun String.startsWithSegment(segment: String): Boolean = this == segment || startsWith("$segment.")
}
