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
import org.vndba.data.vndetails.remote.CHARACTER_DETAILS
import org.vndba.data.vndetails.remote.CharacterDto
import org.vndba.data.vndetails.remote.RELEASE_DETAILS
import org.vndba.data.vndetails.remote.ReleaseDto
import org.vndba.data.vndetails.remote.VnDetailsRemoteDataSource
import org.vndba.support.vndbclient.CharacterSort
import org.vndba.support.vndbclient.ReleaseSort
import org.vndba.support.vndbclient.VnOfFilter
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.characterQuery
import org.vndba.support.vndbclient.releaseQuery
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbtesting.liveVndbModule

/** Runs against the real API, only by `./gradlew contractTest` (`API-TEST-3`). No token needed, 5 requests. */
class VnDetailsContractTest : KoinTest {
    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(vnDetailsDataModule)
            modules(liveVndbModule())
        }

    private val api: VndbApi by inject()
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
    fun charactersOfV4StillDecode() =
        runBlocking {
            val query = characterQuery(CHARACTER_DETAILS, VnOfFilter(VnId(4)), CharacterSort.Id, results = 3)

            val page = api.query<CharacterDto>(query)

            assertEquals(3, page.results.size)
        }

    @Test
    fun releasesOfV4StillDecode() =
        runBlocking {
            val query = releaseQuery(RELEASE_DETAILS, VnOfFilter(VnId(4)), ReleaseSort.Released, results = 3)

            val page = api.query<ReleaseDto>(query)

            assertEquals(3, page.results.size)
        }

    @Test
    fun anUnknownVnGivesNull() =
        runBlocking {
            // Seven digits: the API answers a 400 for an id of eight digits or more (errata E11).
            assertNull(remote.fetchDetails(VnId(9_999_999)))
        }
}
