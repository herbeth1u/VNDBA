package org.vndba.data.vndetails

import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.http.HttpStatusCode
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
    fun anErrorOfTheDataSourceIsRethrownUnchanged() =
        runTest {
            val repository = repository { jsonResponse("{}", HttpStatusCode.InternalServerError) }

            val details = runCatching { repository.fetchDetails(v4) }.exceptionOrNull()

            assertTrue("expected Server, got $details", details is NetworkException.Server)
            assertEquals("POST /vn", (details as NetworkException).endpoint)
        }
}
