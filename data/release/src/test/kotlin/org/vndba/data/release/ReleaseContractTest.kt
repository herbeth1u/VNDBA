package org.vndba.data.release

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.data.release.remote.RELEASE_DETAILS
import org.vndba.data.release.remote.ReleaseDto
import org.vndba.data.release.remote.ReleaseRemoteDataSource
import org.vndba.support.vndbclient.ReleaseSort
import org.vndba.support.vndbclient.VnOfFilter
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.releaseQuery
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbtesting.liveVndbModule

/** Runs against the real API, only by `./gradlew contractTest` (`API-TEST-3`). No token needed, 1 request per test. */
class ReleaseContractTest : KoinTest {
    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(releaseDataModule)
            modules(liveVndbModule())
        }

    private val api: VndbApi by inject()
    private val remote: ReleaseRemoteDataSource by inject()

    @Test
    fun releasesOfV4StillDecode() =
        runBlocking {
            val query = releaseQuery(RELEASE_DETAILS, VnOfFilter(VnId(4)), ReleaseSort.Released, results = 3)

            val page = api.query<ReleaseDto>(query)

            assertEquals(3, page.results.size)
        }

    @Test
    fun aRelease() =
        runBlocking {
            val release = remote.fetchRelease(ReleaseId(711))!!

            assertEquals(ReleaseId(711), release.id)
            val image = release.images.first()
            assertNotNull(image.url)
            assertNotNull(image.type)
        }
}
