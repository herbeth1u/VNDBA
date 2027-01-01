package org.vndba.data.release

import kotlinx.coroutines.flow.toList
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
import org.vndba.data.release.remote.RELEASE_DETAILS
import org.vndba.data.release.remote.ReleaseRemoteDataSource
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbtesting.FakeVndbServer

class ReleaseRemoteDataSourceTest : KoinTest {
    private val server = FakeVndbServer()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(releaseDataModule)
            modules(server.module)
        }

    private val remote: ReleaseRemoteDataSource by inject()

    private val v4 = VnId(4)

    private fun expected(page: Int) =
        Json.parseToJsonElement(
            """{"filters":["vn","=",["id","=","v4"]],"fields":"${RELEASE_DETAILS.value}","sort":"released","reverse":false,""" +
                """"results":100,"page":$page}""",
        )

    @Test
    fun releasePagesSendsTheVnFilterAndFollowsMore() =
        runTest {
            var calls = 0
            server.answer = {
                calls++
                jsonResponse(fixture(if (calls == 1) "real-releases-v4.json" else "edge-releases-shapes.json"))
            }

            val pages = remote.releasePages(v4).toList()

            assertEquals(listOf(3, 2), pages.map { it.results.size })
            assertEquals(listOf(true, false), pages.map { it.more })
            assertEquals(listOf("/kana/release", "/kana/release"), server.requests.map { it.url.encodedPath })
            assertEquals(listOf(expected(page = 1), expected(page = 2)), server.requests.map { it.bodyJson() })
        }

    @Test
    fun theRequestOfARelease() =
        runTest {
            server.answer = { jsonResponse(fixture("edge-releases-shapes.json")) }

            assertEquals(ReleaseId(1), remote.fetchRelease(ReleaseId(1))?.id)

            val request = server.requests.single()
            assertEquals("/kana/release", request.url.encodedPath)
            assertEquals(
                Json.parseToJsonElement(
                    """{"filters":["id","=","r1"],"fields":"${RELEASE_DETAILS.value}","sort":"id","reverse":false,"results":1,"page":1}""",
                ),
                request.bodyJson(),
            )

            server.answer = { jsonResponse("""{"results":[],"more":false}""") }
            assertNull(remote.fetchRelease(ReleaseId(1)))
        }

    @Test
    fun theFlowIsCold() =
        runTest {
            server.answer = { jsonResponse(fixture("edge-releases-shapes.json")) }

            remote.releasePages(v4)

            assertTrue("nothing is sent before a collector starts", server.requests.isEmpty())
        }
}
