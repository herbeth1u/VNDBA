package org.vndba.data.vnlist.remote

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.support.vndbclient.UlistSort
import org.vndba.support.vndbclient.VndbAuth
import org.vndba.support.vndbclient.ulistQuery
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbtesting.liveApi
import org.vndba.support.vndbtesting.requireToken

/**
 * Runs against the real API, only by `./gradlew contractTest` (`API-TEST-3`). Every test reads the token of the
 * environment (`VNDB_TOKEN`) and is skipped without it (`API-TEST-4`). Read requests only: nothing is written to the
 * list. Three requests, and one per 100 entries of the list for the read by id.
 *
 * `countOnUlistStillFails` of the specification is not here: `VndbQuery` never sends a `count` member (`API-PIT-22`),
 * and a raw request would write the `Authorization` header outside `:support:vndbclient`. See errata E9.
 */
class VnListContractTest {
    private val api = liveApi()

    @Test
    fun labelsStillDecode() =
        runBlocking {
            val token = requireToken()

            val labels = VnListRemoteDataSource(api).fetchLabels(token).labels

            assertTrue("the built-in labels exist", labels.any { it.id == 1 })
        }

    @Test
    fun firstPageOfEntriesStillDecodes() =
        runBlocking {
            val token = requireToken()
            // `results` 3 through a query that does not go through the DataSource, which asks for 100.
            val query = ulistQuery(LIST_CARD, null, UlistSort.Id, false, 3, 1)

            val page = api.query<UlistEntryDto>(query, VndbAuth.Token(token))

            assertTrue("at most 3 results", page.results.size <= 3)
        }

    @Test
    fun theReadByIdStillWorks() =
        runBlocking {
            val token = requireToken()
            val remote = VnListRemoteDataSource(api)

            // Over all the pages, so each page starts after the last id of the one before.
            val ids = mutableListOf<VnId>()
            do {
                val page = remote.entriesAfter(token, ids.lastOrNull())
                ids += page.results.map { it.id }
            } while (page.more && page.results.isNotEmpty())

            assertTrue("strictly increasing ids", ids.zipWithNext().all { (previous, next) -> previous.number < next.number })
            println("Entries of the list: ${ids.size}")
        }

    @Test
    fun lastmodSortStillWorks() =
        runBlocking {
            val token = requireToken()
            val remote = VnListRemoteDataSource(api)

            val first = remote.recentEntryPages(token).first()

            val lastmods = first.results.map { it.lastmod }
            assertEquals("lastmod descending", lastmods.sortedDescending(), lastmods)
        }
}
