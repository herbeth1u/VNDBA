package org.vndba.data.vndetails

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.data.vndetails.remote.VnDetailsRemoteDataSource
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbtesting.liveVndbModule

/** Runs against the real API, only by `./gradlew contractTest` (`API-TEST-3`). No token needed, 3 requests. */
class VnDetailsContractTest : KoinTest {
    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(vnDetailsDataModule)
            modules(liveVndbModule())
        }

    private val remote: VnDetailsRemoteDataSource by inject()

    @Test
    fun v4DetailsStillDecode() =
        runBlocking {
            val details = remote.fetchDetails(VnId(4))

            assertNotNull(details)
            assertEquals("CLANNAD", details!!.summary.title)
            assertEquals(false, details.tags.tags.isEmpty())
        }

    @Test
    fun sparseVnStillDecodes() =
        runBlocking {
            val details = remote.fetchDetails(VnId(71586))

            assertNotNull(details)
            assertEquals(VnId(71586), details!!.summary.id)
        }

    @Test
    fun anUnknownVnGivesNull() =
        runBlocking {
            // Seven digits: the API answers a 400 for an id of eight digits or more (errata E11).
            assertNull(remote.fetchDetails(VnId(9_999_999)))
        }
}
