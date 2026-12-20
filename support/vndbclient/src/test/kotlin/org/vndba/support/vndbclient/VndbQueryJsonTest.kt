package org.vndba.support.vndbclient

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.vndba.support.vndbmodel.ReleasedFilterValue

class VndbQueryJsonTest {
    // The `RANK_CARD` set of `docs/api/rankings-and-stats.md`.
    private val rankCard =
        FieldSet(
            "id,title,alttitle,olang,image.thumbnail,image.sexual,image.violence,released,rating,votecount," +
                "length_minutes,length",
        )

    private fun assertBody(
        expected: String,
        query: VndbQuery,
    ) {
        // The text is compared, so the order of the members is checked too.
        assertEquals(Json.parseToJsonElement(expected).toString(), query.toJson().toString())
    }

    @Test
    fun alwaysEmitsTheSixMembersInOrder() {
        assertEquals(
            listOf("filters", "fields", "sort", "reverse", "results", "page"),
            vnQuery(SAMPLE_FIELDS).toJson().keys.toList(),
        )
        assertEquals(
            listOf("filters", "fields", "sort", "reverse", "results", "page"),
            ulistQuery(SAMPLE_FIELDS, LabelFilter(1)).toJson().keys.toList(),
        )
    }

    @Test
    fun aNullFilterIsAnEmptyArray() {
        assertEquals(
            """{"filters":[],"fields":"id,title","sort":"id","reverse":false,"results":10,"page":1}""",
            vnQuery(SAMPLE_FIELDS).toJson().toString(),
        )
    }

    @Test
    fun theBodyOfEachRankingEqualsTheDocumentedBody() {
        val fields = rankCard.value
        assertBody(
            """{"filters":[],"fields":"$fields","sort":"rating","reverse":true,"results":25,"page":2}""",
            vnQuery(rankCard, null, VnSort.Rating, true, 25, 2),
        )
        assertBody(
            """{"filters":[],"fields":"$fields","sort":"votecount","reverse":true,"results":25,"page":1}""",
            vnQuery(rankCard, null, VnSort.VoteCount, true, 25, 1),
        )
        assertBody(
            """{"filters":[],"fields":"$fields","sort":"id","reverse":true,"results":25,"page":3}""",
            vnQuery(rankCard, null, VnSort.Id, true, 25, 3),
        )
        assertBody(
            """{"filters":["released","<=","2026-12-16"],"fields":"$fields","sort":"released","reverse":true,"results":25,"page":1}""",
            vnQuery(
                rankCard,
                ReleasedFilter(OrderingOperator.LessOrEqual, ReleasedFilterValue.OfDate("2026-12-16")),
                VnSort.Released,
                true,
                25,
                1,
            ),
        )
    }

    @Test
    fun theSearchBodyEqualsTheDocumentedBody() {
        assertBody(
            """{"filters":["search","=","clannad"],"fields":"${rankCard.value}","sort":"searchrank","reverse":false,"results":20,"page":1}""",
            vnQuery(rankCard, SearchFilter("clannad"), VnSort.SearchRank, false, 20, 1),
        )
    }

    @Test
    fun theUlistAndDetailsBodiesEqualTheDocumentedBodies() {
        assertBody(
            """{"filters":[],"fields":"id,lastmod","sort":"lastmod","reverse":true,"results":100,"page":1}""",
            ulistQuery(FieldSet("id,lastmod"), null, UlistSort.LastMod, true, 100, 1),
        )
        assertBody(
            """{"filters":["vn","=",["id","=","v4"]],"fields":"id,name","sort":"id","reverse":false,"results":100,"page":1}""",
            characterQuery(
                FieldSet("id,name"),
                VnOfFilter(
                    org.vndba.support.vndbmodel
                        .VnId(4),
                ),
                CharacterSort.Id,
                false,
                100,
                1,
            ),
        )
    }

    @Test
    fun noOtherMemberIsEver() {
        val keys = vnQuery(SAMPLE_FIELDS, SearchFilter("x"), VnSort.SearchRank, results = 100).toJson().keys
        assertFalse("user" in keys)
        assertFalse("count" in keys)
        assertFalse("compact_filters" in keys)
        assertFalse("normalized_filters" in keys)
        assertEquals(6, keys.size)
    }
}
