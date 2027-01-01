package org.vndba.data.character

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
import org.vndba.data.character.remote.CHARACTER_DETAILS
import org.vndba.data.character.remote.CharacterRemoteDataSource
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbtesting.FakeVndbServer

class CharacterRemoteDataSourceTest : KoinTest {
    private val server = FakeVndbServer()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(characterDataModule)
            modules(server.module)
        }

    private val remote: CharacterRemoteDataSource by inject()

    private val v4 = VnId(4)

    private fun expected(page: Int) =
        Json.parseToJsonElement(
            """{"filters":["vn","=",["id","=","v4"]],"fields":"${CHARACTER_DETAILS.value}","sort":"id","reverse":false,""" +
                """"results":100,"page":$page}""",
        )

    @Test
    fun characterPagesSendsTheVnFilterAndFollowsMore() =
        runTest {
            var calls = 0
            server.answer = {
                calls++
                jsonResponse(fixture(if (calls == 1) "real-characters-v4.json" else "edge-characters-shapes.json"))
            }

            val pages = remote.characterPages(v4).toList()

            assertEquals(listOf(3, 2), pages.map { it.results.size })
            assertEquals(listOf(true, false), pages.map { it.more })
            assertEquals(listOf("/kana/character", "/kana/character"), server.requests.map { it.url.encodedPath })
            assertEquals(listOf(expected(page = 1), expected(page = 2)), server.requests.map { it.bodyJson() })
        }

    @Test
    fun theRequestOfACharacter() =
        runTest {
            server.answer = { jsonResponse(fixture("edge-characters-shapes.json")) }

            assertEquals(CharacterId(1), remote.fetchCharacter(CharacterId(1))?.id)

            val request = server.requests.single()
            assertEquals("/kana/character", request.url.encodedPath)
            assertEquals(
                Json.parseToJsonElement(
                    """{"filters":["id","=","c1"],"fields":"${CHARACTER_DETAILS.value}","sort":"id","reverse":false,"results":1,"page":1}""",
                ),
                request.bodyJson(),
            )

            server.answer = { jsonResponse("""{"results":[],"more":false}""") }
            assertNull(remote.fetchCharacter(CharacterId(1)))
        }

    @Test
    fun theFlowIsCold() =
        runTest {
            server.answer = { jsonResponse(fixture("edge-characters-shapes.json")) }

            remote.characterPages(v4)

            assertTrue("nothing is sent before a collector starts", server.requests.isEmpty())
        }
}
