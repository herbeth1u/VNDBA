package org.vndba.data.vndetails

import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkException
import org.vndba.core.testing.CountingDispatcher
import org.vndba.core.testing.fixture
import org.vndba.core.testing.jsonResponse
import org.vndba.support.vndbmodel.VnId

/** The functions of lot L2 behave as before, with the Repository of lot L3 (`L2-I16`). */
class VnDetailsRepositoryTest {
    private val v4 = VnId(4)
    private var opened: DetailsHarness? = null

    @After
    fun tearDown() {
        opened?.close()
    }

    /** The Repository over an in-memory database, a fixed clock, the counting dispatcher and a recording reporter. */
    private fun repository(respond: MockRequestHandler): VnDetailsRepository = DetailsHarness(CountingDispatcher(), respond).also { opened = it }.repository

    @Test
    fun fetchDetailsReturnsTheModel() =
        runTest {
            val repository = repository { jsonResponse(fixture("real-vn-v4-details.json")) }

            val details = repository.fetchDetails(v4)

            assertNotNull(details)
            assertEquals(v4, details!!.summary.id)
            assertEquals("CLANNAD", details.summary.title)
            assertTrue(details.tags.isNotEmpty())
            assertTrue(details.voiceActors.isNotEmpty())
        }

    @Test
    fun fetchDetailsReturnsNullForAnEmptyResult() =
        runTest {
            val repository = repository { jsonResponse("""{"results":[],"more":false}""") }

            assertNull(repository.fetchDetails(VnId(999_999_999)))
        }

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
            assertEquals(listOf("c1", "c2"), pages.last().items.map { it.id })
        }

    @Test
    fun releasePagesMapEveryPage() =
        runTest {
            var calls = 0
            val repository =
                repository {
                    calls++
                    jsonResponse(fixture(if (calls == 1) "real-releases-v4.json" else "edge-releases-shapes.json"))
                }

            val pages = repository.releasePages(v4).toList()

            assertEquals(listOf(3, 2), pages.map { it.items.size })
            assertEquals(listOf(true, false), pages.map { it.hasMore })
            assertEquals(listOf("r1", "r2"), pages.last().items.map { it.id })
        }

    @Test
    fun anErrorOfTheDataSourceIsRethrownUnchanged() =
        runTest {
            val repository = repository { jsonResponse("{}", HttpStatusCode.InternalServerError) }

            val details = runCatching { repository.fetchDetails(v4) }.exceptionOrNull()
            val characters = runCatching { repository.characterPages(v4).toList() }.exceptionOrNull()

            assertTrue("expected Server, got $details", details is NetworkException.Server)
            assertTrue("expected Server, got $characters", characters is NetworkException.Server)
            assertEquals("POST /vn", (details as NetworkException).endpoint)
            assertEquals("POST /character", (characters as NetworkException).endpoint)
        }
}
