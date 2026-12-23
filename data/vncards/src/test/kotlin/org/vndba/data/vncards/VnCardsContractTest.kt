package org.vndba.data.vncards

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.core.testing.fixture
import org.vndba.data.vncards.remote.RANK_CARD
import org.vndba.data.vncards.remote.VnCardsRemoteDataSource
import org.vndba.support.vndbclient.SearchFilter
import org.vndba.support.vndbclient.VnSort
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.vnQuery
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.ReleasedFilterValue
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbtesting.liveVndbModule

/** Runs against the real API, only by `./gradlew contractTest` (`API-TEST-3`). No token needed, 8 requests. */
class VnCardsContractTest : KoinTest {
    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(vnCardsDataModule)
            modules(liveVndbModule())
        }

    private val api: VndbApi by inject()
    private val remote: VnCardsRemoteDataSource by inject()

    @Test
    fun searchStillReturnsTheBestMatchFirst() =
        runBlocking {
            val page = remote.search("clannad")

            assertEquals(VnId(4), page.results.first().id)
            assertTrue("at most 20 results", page.results.size <= 20)
        }

    @Test
    fun rankingsStillReturn25Cards() =
        runBlocking {
            val rankings =
                listOf(
                    remote.top(),
                    remote.mostVoted(),
                    remote.newlyAdded(),
                    remote.newlyReleased(ReleasedFilterValue.Today),
                )

            rankings.forEach { assertEquals(25, it.results.size) }
        }

    @Test
    fun newlyReleasedNeverReturnsTba() =
        runBlocking {
            val cards = remote.newlyReleased(ReleasedFilterValue.Today).results

            val states = cards.map { Released.parse(it.released) }
            assertTrue("no TBA and no unknown date: $states", states.none { it == null || it is Released.Tba })
        }

    @Test
    fun theRecordedFixturesStillMatchTheShapeOfALiveResponse() =
        runBlocking {
            val body = api.query<JsonObject>(vnQuery(RANK_CARD, SearchFilter("clannad"), VnSort.SearchRank, results = 3))
            val recorded = Json.parseToJsonElement(fixture("real-search-clannad.json")).jsonObject

            val liveKeys = body.results.first().keys
            val recordedKeys =
                recorded
                    .getValue("results")
                    .jsonArray
                    .first()
                    .jsonObject.keys
            assertEquals(recordedKeys, liveKeys)
        }
}
