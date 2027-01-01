package org.vndba.support.vndbclient

import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.ReleasedFilterValue
import org.vndba.support.vndbmodel.VnId

class VndbFilterJsonTest {
    private fun json(filter: VndbFilter): String = filter.toJson().toString()

    @Test
    fun idFilter() = assertEquals("""["id","=","v17"]""", json(IdFilter(VnId(17))))

    @Test
    fun idAfterFilter() = assertEquals("""["id",">","v123"]""", json(IdAfterFilter(VnId(123))))

    @Test
    fun searchFilter() = assertEquals("""["search","=","clannad"]""", json(SearchFilter("clannad")))

    @Test
    fun languageFilter() = assertEquals("""["lang","=","en"]""", json(LanguageFilter("en")))

    @Test
    fun originalLanguageFilter() = assertEquals("""["olang","=","ja"]""", json(OriginalLanguageFilter("ja")))

    @Test
    fun platformFilter() = assertEquals("""["platform","=","win"]""", json(PlatformFilter("win")))

    @Test
    fun tagFilterWithBothDefaultsIsThePlainForm() = assertEquals("""["tag","=","g505"]""", json(TagFilter("g505")))

    @Test
    fun tagFilterWithSpoilerAndLevel() = assertEquals("""["tag","=",["g505",1,1.5]]""", json(TagFilter("g505", maxSpoiler = 1, minLevel = 1.5)))

    @Test
    fun tagFilterLevelAlwaysHasAFractionalPart() = assertEquals("""["tag","=",["g505",0,1.0]]""", json(TagFilter("g505", maxSpoiler = 0, minLevel = 1.0)))

    @Test
    fun lengthFilter() = assertEquals("""["length","!=",3]""", json(LengthFilter(EqualityOperator.NotEqual, 3)))

    @Test
    fun releasedFilterWithADate() =
        assertEquals(
            """["released",">=","2020-01-01"]""",
            json(ReleasedFilter(OrderingOperator.GreaterOrEqual, ReleasedFilterValue.OfDate("2020-01-01"))),
        )

    @Test
    fun releasedFilterWithToday() =
        assertEquals(
            """["released","<=","today"]""",
            json(ReleasedFilter(OrderingOperator.LessOrEqual, ReleasedFilterValue.Today)),
        )

    @Test
    fun releasedFilterWithUnknown() =
        assertEquals(
            """["released","=","unknown"]""",
            json(ReleasedFilter(OrderingOperator.Equal, ReleasedFilterValue.Unknown)),
        )

    @Test
    fun ratingFilter() = assertEquals("""["rating",">=",80]""", json(RatingFilter(OrderingOperator.GreaterOrEqual, 80)))

    @Test
    fun voteCountFilter() = assertEquals("""["votecount",">=",100]""", json(VoteCountFilter(OrderingOperator.GreaterOrEqual, 100)))

    @Test
    fun devStatusFilter() = assertEquals("""["devstatus","=",0]""", json(DevStatusFilter(EqualityOperator.Equal, 0)))

    @Test
    fun labelFilter() = assertEquals("""["label","!=",7]""", json(LabelFilter(7, EqualityOperator.NotEqual)))

    @Test
    fun labelFilterDefaultsToEqual() = assertEquals("""["label","=",7]""", json(LabelFilter(7)))

    @Test
    fun vnOfFilter() = assertEquals("""["vn","=",["id","=","v4"]]""", json(VnOfFilter(VnId(4))))

    @Test
    fun theFiltersOfAnEntity() {
        listOf(
            Triple(CharacterIdFilter(CharacterId(17)), """["id","=","c17"]""", 1),
            Triple(ReleaseIdFilter(ReleaseId(17)), """["id","=","r17"]""", 1),
            Triple(VnWithCharacterFilter(CharacterId(17)), """["character","=",["id","=","c17"]]""", 2),
            Triple(VnWithReleaseFilter(ReleaseId(17)), """["release","=",["id","=","r17"]]""", 2),
        ).forEach { (filter, expected, count) ->
            assertEquals(expected, json(filter))
            assertEquals(expected, count, filter.predicateCount)
        }
    }

    @Test
    fun andFilter() =
        assertEquals(
            """["and",["id","=","v1"],["search","=","x"]]""",
            json(AndFilter(listOf(SearchFilter("x"), IdFilter(VnId(1))).reversed())),
        )

    @Test
    fun orFilter() =
        assertEquals(
            """["or",["id","=","v1"],["id","=","v2"]]""",
            json(OrFilter(listOf(IdFilter(VnId(1)), IdFilter(VnId(2))))),
        )

    @Test
    fun anyOfIdsWithOneIdIsAnIdFilter() = assertEquals("""["id","=","v5"]""", json(anyOfIds(listOf(VnId(5)))))

    @Test
    fun anyOfIdsWithTwoIdsIsAnOr() = assertEquals("""["or",["id","=","v5"],["id","=","v6"]]""", json(anyOfIds(listOf(VnId(5), VnId(6)))))

    @Test
    fun nestedCombinatorsKeepTheirOrder() {
        val filter =
            AndFilter(
                listOf(
                    OrFilter(listOf(LanguageFilter("en"), LanguageFilter("ja"))),
                    SearchFilter("x"),
                    RatingFilter(OrderingOperator.Greater, 50),
                ),
            )
        assertEquals(
            """["and",["or",["lang","=","en"],["lang","=","ja"]],["search","=","x"],["rating",">",50]]""",
            json(filter),
        )
    }

    @Test
    fun aSearchTextIsEscapedByTheSerializerNotByConcatenation() {
        assertEquals("""["search","=","a\"b\\c"]""", json(SearchFilter("a\"b\\c")))
    }
}
