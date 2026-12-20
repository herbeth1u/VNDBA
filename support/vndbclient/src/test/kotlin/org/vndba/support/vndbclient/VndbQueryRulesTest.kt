package org.vndba.support.vndbclient

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import org.vndba.support.vndbmodel.VnId

class VndbQueryRulesTest {
    private fun assertRejected(
        label: String,
        block: () -> Any,
    ): IllegalArgumentException {
        try {
            val built = block()
            fail("$label must be rejected, got $built")
        } catch (expected: IllegalArgumentException) {
            return expected
        }
        error("unreachable")
    }

    private val search = SearchFilter("clannad")

    @Test
    fun resultsBelowOneAreRejected() {
        listOf(0, -1).forEach { n -> assertRejected("results $n") { vnQuery(SAMPLE_FIELDS, results = n) } }
    }

    @Test
    fun aResultsOf1Or1000IsBuilt() {
        // The factory has no upper bound: the setting decides at send time.
        assertEquals(1, vnQuery(SAMPLE_FIELDS, results = 1).results)
        assertEquals(1000, vnQuery(SAMPLE_FIELDS, results = 1000).results)
    }

    @Test
    fun pageBelowOneIsRejected() {
        listOf(0, -1).forEach { n -> assertRejected("page $n") { vnQuery(SAMPLE_FIELDS, page = n) } }
        assertEquals(1, vnQuery(SAMPLE_FIELDS, page = 1).page)
    }

    @Test
    fun aFilterOnTheWrongEndpointIsRejected() {
        assertRejected("label on /vn") { vnQuery(SAMPLE_FIELDS, LabelFilter(1)) }
        assertRejected("id on /ulist") { ulistQuery(SAMPLE_FIELDS, IdFilter(VnId(1))) }
        assertRejected("vn-of on /vn") { vnQuery(SAMPLE_FIELDS, VnOfFilter(VnId(1))) }
        assertRejected("search on /release") { releaseQuery(SAMPLE_FIELDS, search) }
        assertRejected("id on /character") { characterQuery(SAMPLE_FIELDS, IdFilter(VnId(1))) }
        vnQuery(SAMPLE_FIELDS, IdFilter(VnId(1)))
        ulistQuery(SAMPLE_FIELDS, LabelFilter(1))
        releaseQuery(SAMPLE_FIELDS, VnOfFilter(VnId(1)))
        characterQuery(SAMPLE_FIELDS, VnOfFilter(VnId(1)))
    }

    @Test
    fun predicateCountIsTheSumOfTheLeaves() {
        assertEquals(0, vnQuery(SAMPLE_FIELDS).predicateCount)
        assertEquals(1, vnQuery(SAMPLE_FIELDS, search).predicateCount)
        assertEquals(2, releaseQuery(SAMPLE_FIELDS, VnOfFilter(VnId(1))).predicateCount)
        assertEquals(3, vnQuery(SAMPLE_FIELDS, AndFilter(listOf(search, OrFilter(listOf(IdFilter(VnId(1)), IdFilter(VnId(2))))))).predicateCount)
    }

    @Test
    fun searchRankNeedsASearchFilter() {
        assertRejected("no filter") { vnQuery(SAMPLE_FIELDS, null, VnSort.SearchRank) }
        assertRejected("id filter") { vnQuery(SAMPLE_FIELDS, IdFilter(VnId(1)), VnSort.SearchRank) }
        assertRejected("or of searches") {
            vnQuery(SAMPLE_FIELDS, OrFilter(listOf(search, SearchFilter("other"))), VnSort.SearchRank)
        }
    }

    @Test
    fun searchRankIsAcceptedWithOneSearchFilter() {
        assertEquals("searchrank", vnQuery(SAMPLE_FIELDS, search, VnSort.SearchRank).sortKey)
        assertEquals("searchrank", ulistQuery(SAMPLE_FIELDS, search, UlistSort.SearchRank).sortKey)
    }

    @Test
    fun searchRankIsAcceptedInAnAndWithExactlyOneSearch() {
        val filter = AndFilter(listOf(search, LanguageFilter("en")))
        assertEquals("searchrank", vnQuery(SAMPLE_FIELDS, filter, VnSort.SearchRank).sortKey)
    }

    @Test
    fun searchRankIsRejectedInAnAndWithTwoSearches() {
        val filter = AndFilter(listOf(search, SearchFilter("other")))
        assertRejected("two searches") { vnQuery(SAMPLE_FIELDS, filter, VnSort.SearchRank) }
    }

    @Test
    fun withPageRunsTheSameChecks() {
        val query = vnQuery(SAMPLE_FIELDS)
        assertEquals(3, query.withPage(3).page)
        assertRejected("page 0") { query.withPage(0) }
    }

    @Test
    fun theFirstFailingCheckWins() {
        // Everything is wrong: results is checked first, then page, then the endpoint of the filter.
        assertRejected("all wrong") { vnQuery(SAMPLE_FIELDS, LabelFilter(1), VnSort.SearchRank, results = 0, page = 0) }
            .also { assertEquals(true, it.message.orEmpty().startsWith("results")) }
        assertRejected("page and filter") { vnQuery(SAMPLE_FIELDS, LabelFilter(1), VnSort.SearchRank, page = 0) }
            .also { assertEquals(true, it.message.orEmpty().startsWith("page")) }
        assertRejected("filter and sort") { vnQuery(SAMPLE_FIELDS, LabelFilter(1), VnSort.SearchRank) }
            .also { assertEquals(true, it.message.orEmpty().contains("not accepted")) }
    }
}
