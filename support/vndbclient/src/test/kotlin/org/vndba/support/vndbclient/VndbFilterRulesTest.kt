package org.vndba.support.vndbclient

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId

class VndbFilterRulesTest {
    private fun assertRejected(
        label: String,
        block: () -> Any,
    ) {
        try {
            val built = block()
            fail("$label must be rejected, got $built")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun everyOutOfRangeValueIsRejected() {
        listOf(0, 6).forEach { n -> assertRejected("length $n") { LengthFilter(EqualityOperator.Equal, n) } }
        listOf(9, 101).forEach { n -> assertRejected("rating $n") { RatingFilter(OrderingOperator.Equal, n) } }
        listOf(3, -1).forEach { n -> assertRejected("devstatus $n") { DevStatusFilter(EqualityOperator.Equal, n) } }
        assertRejected("label -1") { LabelFilter(-1) }
        listOf(3, -1).forEach { n -> assertRejected("spoiler $n") { TagFilter("g1", maxSpoiler = n) } }
        listOf(-0.1, 3.1).forEach { n -> assertRejected("level $n") { TagFilter("g1", minLevel = n) } }
        assertRejected("vote count -1") { VoteCountFilter(OrderingOperator.Equal, -1) }
    }

    @Test
    fun everyBoundaryValueIsAccepted() {
        listOf(1, 5).forEach { LengthFilter(EqualityOperator.Equal, it) }
        listOf(10, 100).forEach { RatingFilter(OrderingOperator.Equal, it) }
        listOf(0, 2).forEach { DevStatusFilter(EqualityOperator.Equal, it) }
        LabelFilter(0)
        listOf(0, 2).forEach { TagFilter("g1", maxSpoiler = it) }
        listOf(0.0, 3.0).forEach { TagFilter("g1", minLevel = it) }
        VoteCountFilter(OrderingOperator.Equal, 0)
    }

    @Test
    fun chineseCodeZhIsRejected() {
        assertRejected("lang zh") { LanguageFilter("zh") }
        assertRejected("olang zh") { OriginalLanguageFilter("zh") }
    }

    @Test
    fun zhHansAndZhHantAreAccepted() {
        listOf("zh-Hans", "zh-Hant").forEach {
            LanguageFilter(it)
            OriginalLanguageFilter(it)
        }
    }

    @Test
    fun blankTextAndCodesAreRejected() {
        listOf("", "  ").forEach { text ->
            assertRejected("search '$text'") { SearchFilter(text) }
            assertRejected("lang '$text'") { LanguageFilter(text) }
            assertRejected("olang '$text'") { OriginalLanguageFilter(text) }
            assertRejected("platform '$text'") { PlatformFilter(text) }
        }
    }

    @Test
    fun combinatorsNeedTwoOperands() {
        assertRejected("and of none") { AndFilter(emptyList()) }
        assertRejected("and of one") { AndFilter(listOf(IdFilter(VnId(1)))) }
        assertRejected("or of none") { OrFilter(emptyList()) }
        assertRejected("or of one") { OrFilter(listOf(IdFilter(VnId(1)))) }
    }

    @Test
    fun combinatorsRejectAnEmptyEndpointIntersection() {
        assertRejected("and of label and vn-of") { AndFilter(listOf(LabelFilter(1), VnOfFilter(VnId(1)))) }
        assertRejected("or of id and label") { OrFilter(listOf(IdFilter(VnId(1)), LabelFilter(1))) }
    }

    @Test
    fun endpointsOfACombinatorIsTheIntersection() {
        assertEquals(
            setOf(VndbEndpoint.Vn, VndbEndpoint.Ulist),
            AndFilter(listOf(SearchFilter("a"), LengthFilter(EqualityOperator.Equal, 1))).endpoints,
        )
        assertEquals(
            setOf(VndbEndpoint.Vn),
            AndFilter(listOf(SearchFilter("a"), IdFilter(VnId(1)))).endpoints,
        )
        assertEquals(
            setOf(VndbEndpoint.Ulist),
            AndFilter(listOf(SearchFilter("a"), LabelFilter(1))).endpoints,
        )
    }

    @Test
    fun idAfterFilterIsForTheListOnly() {
        val filter = IdAfterFilter(VnId(123))
        assertEquals(setOf(VndbEndpoint.Ulist), filter.endpoints)
        assertEquals(1, filter.predicateCount)
    }

    @Test
    fun theEndpointsOfTheFiltersOfAnEntity() {
        assertEquals(setOf(VndbEndpoint.Character), CharacterIdFilter(CharacterId(17)).endpoints)
        assertEquals(setOf(VndbEndpoint.Release), ReleaseIdFilter(ReleaseId(17)).endpoints)
        assertEquals(setOf(VndbEndpoint.Vn), VnWithCharacterFilter(CharacterId(17)).endpoints)
        assertEquals(setOf(VndbEndpoint.Vn), VnWithReleaseFilter(ReleaseId(17)).endpoints)
    }

    @Test
    fun anyOfIdsRejectsZeroAndMoreThan100() {
        assertRejected("no id") { anyOfIds(emptyList()) }
        assertRejected("101 ids") { anyOfIds(ids(101)) }
        assertRejected("maxIds 0") { anyOfIds(ids(1), maxIds = 0) }
    }

    @Test
    fun anyOfIdsAccepts100() {
        val filter = anyOfIds(ids(100))
        assertTrue(filter is OrFilter)
        assertEquals(100, filter.predicateCount)
    }

    @Test
    fun anyOfIdsHonoursAnotherMaximum() {
        anyOfIds(ids(150), maxIds = 200)
        assertRejected("3 ids with a maximum of 2") { anyOfIds(ids(3), maxIds = 2) }
    }

    @Test
    fun tagIdMustMatchG() {
        listOf("", "g", "505", "i505", "G505", "g50x", "g 505").forEach { id ->
            assertRejected("tag '$id'") { TagFilter(id) }
        }
        TagFilter("g505")
    }

    @Test
    fun aMessageNeverHoldsMoreThan40CharactersOfAUserValue() {
        val long = "g" + "x".repeat(200)
        try {
            TagFilter(long)
            fail("must be rejected")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().length < 120)
        }
    }

    private fun ids(count: Int): List<VnId> = (1..count).map { VnId(it) }
}
