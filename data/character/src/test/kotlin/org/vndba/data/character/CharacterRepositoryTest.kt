package org.vndba.data.character

import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkException
import org.vndba.core.testing.CountingDispatcher
import org.vndba.core.testing.fixture
import org.vndba.core.testing.jsonResponse
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.VnId

/** The requests of lot L2 through the Repository (`L2-I16`). */
class CharacterRepositoryTest {
    private val v4 = VnId(4)
    private var opened: CharacterHarness? = null

    @After
    fun tearDown() {
        opened?.close()
    }

    /** The Repository over an in-memory database, a fixed clock, the counting dispatcher and a recording reporter. */
    private fun repository(respond: MockRequestHandler): CharacterRepository = CharacterHarness(CountingDispatcher(), respond).also { opened = it }.repository

    @Test
    fun characterPagesMapEveryPage() =
        runTest {
            var calls = 0
            val repository =
                repository {
                    calls++
                    jsonResponse(fixture(if (calls == 1) "real-characters-v4.json" else "edge-characters-shapes.json"))
                }

            val pages = repository.characterPages(v4).toList()

            assertEquals(listOf(3, 2), pages.map { it.items.size })
            assertEquals(listOf(true, false), pages.map { it.hasMore })
            assertEquals(listOf(CharacterId(1), CharacterId(2)), pages.last().items.map { it.id })
        }

    @Test
    fun anErrorOfTheDataSourceIsRethrownUnchanged() =
        runTest {
            val repository = repository { jsonResponse("{}", HttpStatusCode.InternalServerError) }

            val failure = runCatching { repository.characterPages(v4).toList() }.exceptionOrNull()

            assertTrue("expected Server, got $failure", failure is NetworkException.Server)
            assertEquals("POST /character", (failure as NetworkException).endpoint)
        }
}
