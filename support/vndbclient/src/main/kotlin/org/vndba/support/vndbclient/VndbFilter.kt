package org.vndba.support.vndbclient

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.ReleasedFilterValue
import org.vndba.support.vndbmodel.VnId

private const val MAX_ECHOED_CHARS = 40
private const val CHINESE_ALIAS = "zh"
private val TAG_ID = Regex("g[0-9]+")
private const val MAX_LENGTH_CATEGORY = 5
private const val MIN_RATING = 10
private const val MAX_RATING = 100
private const val MAX_TAG_LEVEL = 3.0
private val LENGTH_RANGE = 1..MAX_LENGTH_CATEGORY
private val RATING_RANGE = MIN_RATING..MAX_RATING
private val DEV_STATUS_RANGE = 0..2
private val SPOILER_RANGE = 0..2
private val TAG_LEVEL_RANGE = 0.0..MAX_TAG_LEVEL
private const val MIN_COMBINATOR_OPERANDS = 2

private val VN_ONLY = setOf(VndbEndpoint.Vn)
private val VN_AND_ULIST = setOf(VndbEndpoint.Vn, VndbEndpoint.Ulist)
private val ULIST_ONLY = setOf(VndbEndpoint.Ulist)
private val CHARACTER_ONLY = setOf(VndbEndpoint.Character)
private val RELEASE_ONLY = setOf(VndbEndpoint.Release)
private val CHARACTER_AND_RELEASE = setOf(VndbEndpoint.Character, VndbEndpoint.Release)

private fun predicate(
    name: String,
    symbol: String,
    value: JsonElement,
): JsonElement = JsonArray(listOf(JsonPrimitive(name), JsonPrimitive(symbol), value))

private fun echo(value: String): String = value.take(MAX_ECHOED_CHARS)

/**
 * A filter is a closed type: the typed builder of `API-FLT-1`. There is no operator to negate a filter (`API-PIT-21`).
 * The JSON of each filter is in the table `Filter JSON` of the specification; the ranges are checked by `require` in
 * the constructors, with a message that names the filter and never holds a user value longer than 40 characters.
 */
sealed class VndbFilter {
    /** The endpoints on which the filter is accepted (the verified tables of `API-FLT-2`). */
    abstract val endpoints: Set<VndbEndpoint>

    internal abstract val predicateCount: Int

    internal abstract fun toJson(): JsonElement
}

class IdFilter(
    val id: VnId,
) : VndbFilter() {
    override val endpoints: Set<VndbEndpoint> = VN_ONLY
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement = predicate("id", "=", JsonPrimitive(id.toString()))
}

/** The entries of the list whose VN id is strictly greater than [id]: the next page of a read by id. */
class IdAfterFilter(
    val id: VnId,
) : VndbFilter() {
    override val endpoints: Set<VndbEndpoint> = ULIST_ONLY
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement = predicate("id", ">", JsonPrimitive(id.toString()))
}

class SearchFilter(
    val text: String,
) : VndbFilter() {
    init {
        require(text.isNotBlank()) { "SearchFilter: the text is blank" }
    }

    override val endpoints: Set<VndbEndpoint> = VN_AND_ULIST
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement = predicate("search", "=", JsonPrimitive(text))
}

private fun requireLanguageCode(
    filter: String,
    code: String,
) {
    require(code.isNotBlank()) { "$filter: the code is blank" }
    require(code != CHINESE_ALIAS) { "$filter: use zh-Hans or zh-Hant, not zh" }
}

class LanguageFilter(
    val code: String,
) : VndbFilter() {
    init {
        requireLanguageCode("LanguageFilter", code)
    }

    override val endpoints: Set<VndbEndpoint> = VN_AND_ULIST
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement = predicate("lang", "=", JsonPrimitive(code))
}

class OriginalLanguageFilter(
    val code: String,
) : VndbFilter() {
    init {
        requireLanguageCode("OriginalLanguageFilter", code)
    }

    override val endpoints: Set<VndbEndpoint> = VN_ONLY
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement = predicate("olang", "=", JsonPrimitive(code))
}

class PlatformFilter(
    val code: String,
) : VndbFilter() {
    init {
        require(code.isNotBlank()) { "PlatformFilter: the code is blank" }
    }

    override val endpoints: Set<VndbEndpoint> = VN_ONLY
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement = predicate("platform", "=", JsonPrimitive(code))
}

class TagFilter(
    val tagId: String,
    val maxSpoiler: Int = 0,
    val minLevel: Double = 0.0,
) : VndbFilter() {
    init {
        require(TAG_ID.matches(tagId)) { "TagFilter: the tag id must be g and digits, was ${echo(tagId)}" }
        require(maxSpoiler in SPOILER_RANGE) { "TagFilter: maxSpoiler must be in 0..2, was $maxSpoiler" }
        require(minLevel in TAG_LEVEL_RANGE) { "TagFilter: minLevel must be in 0.0..3.0, was $minLevel" }
    }

    override val endpoints: Set<VndbEndpoint> = VN_ONLY
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement {
        val value: JsonElement =
            if (maxSpoiler == 0 && minLevel == 0.0) {
                JsonPrimitive(tagId)
            } else {
                JsonArray(listOf(JsonPrimitive(tagId), JsonPrimitive(maxSpoiler), JsonPrimitive(minLevel)))
            }
        return predicate("tag", "=", value)
    }
}

class LengthFilter(
    val operator: EqualityOperator,
    val category: Int,
) : VndbFilter() {
    init {
        require(category in LENGTH_RANGE) { "LengthFilter: the category must be in 1..5, was $category" }
    }

    override val endpoints: Set<VndbEndpoint> = VN_AND_ULIST
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement = predicate("length", operator.symbol, JsonPrimitive(category))
}

class ReleasedFilter(
    val operator: OrderingOperator,
    val value: ReleasedFilterValue,
) : VndbFilter() {
    override val endpoints: Set<VndbEndpoint> = VN_ONLY
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement {
        val text =
            when (value) {
                is ReleasedFilterValue.OfDate -> value.value
                ReleasedFilterValue.Today -> "today"
                ReleasedFilterValue.Unknown -> "unknown"
            }
        return predicate("released", operator.symbol, JsonPrimitive(text))
    }
}

class RatingFilter(
    val operator: OrderingOperator,
    val value: Int,
) : VndbFilter() {
    init {
        require(value in RATING_RANGE) { "RatingFilter: the value must be in 10..100, was $value" }
    }

    override val endpoints: Set<VndbEndpoint> = VN_AND_ULIST
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement = predicate("rating", operator.symbol, JsonPrimitive(value))
}

class VoteCountFilter(
    val operator: OrderingOperator,
    val value: Int,
) : VndbFilter() {
    init {
        require(value >= 0) { "VoteCountFilter: the value must be at least 0, was $value" }
    }

    override val endpoints: Set<VndbEndpoint> = VN_ONLY
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement = predicate("votecount", operator.symbol, JsonPrimitive(value))
}

class DevStatusFilter(
    val operator: EqualityOperator,
    val value: Int,
) : VndbFilter() {
    init {
        require(value in DEV_STATUS_RANGE) { "DevStatusFilter: the value must be in 0..2, was $value" }
    }

    override val endpoints: Set<VndbEndpoint> = VN_ONLY
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement = predicate("devstatus", operator.symbol, JsonPrimitive(value))
}

class LabelFilter(
    val labelId: Int,
    val operator: EqualityOperator = EqualityOperator.Equal,
) : VndbFilter() {
    init {
        require(labelId >= 0) { "LabelFilter: the label id must be at least 0, was $labelId" }
    }

    override val endpoints: Set<VndbEndpoint> = ULIST_ONLY
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement = predicate("label", operator.symbol, JsonPrimitive(labelId))
}

/** The characters or the releases of one VN: `["vn","=",["id","=","v4"]]`. It counts 2 predicates. */
class VnOfFilter(
    val id: VnId,
) : VndbFilter() {
    override val endpoints: Set<VndbEndpoint> = CHARACTER_AND_RELEASE
    override val predicateCount: Int = 2

    override fun toJson(): JsonElement = predicate("vn", "=", IdFilter(id).toJson())
}

/** One character: `["id","=","c17"]`. */
class CharacterIdFilter(
    val id: CharacterId,
) : VndbFilter() {
    override val endpoints: Set<VndbEndpoint> = CHARACTER_ONLY
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement = predicate("id", "=", JsonPrimitive(id.toString()))
}

/** One release: `["id","=","r17"]`. */
class ReleaseIdFilter(
    val id: ReleaseId,
) : VndbFilter() {
    override val endpoints: Set<VndbEndpoint> = RELEASE_ONLY
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement = predicate("id", "=", JsonPrimitive(id.toString()))
}

/** The visual novels of one character: `["character","=",["id","=","c17"]]`. It counts 2 predicates. */
class VnWithCharacterFilter(
    val id: CharacterId,
) : VndbFilter() {
    override val endpoints: Set<VndbEndpoint> = VN_ONLY
    override val predicateCount: Int = 2

    override fun toJson(): JsonElement = predicate("character", "=", CharacterIdFilter(id).toJson())
}

/** The visual novels of one release: `["release","=",["id","=","r17"]]`. It counts 2 predicates. */
class VnWithReleaseFilter(
    val id: ReleaseId,
) : VndbFilter() {
    override val endpoints: Set<VndbEndpoint> = VN_ONLY
    override val predicateCount: Int = 2

    override fun toJson(): JsonElement = predicate("release", "=", ReleaseIdFilter(id).toJson())
}

private fun intersection(operands: List<VndbFilter>): Set<VndbEndpoint> =
    operands.map { it.endpoints }.reduce { accumulated, next -> accumulated intersect next }

private fun requireCombinable(
    name: String,
    operands: List<VndbFilter>,
) {
    require(operands.size >= MIN_COMBINATOR_OPERANDS) { "$name: at least 2 operands are needed, got ${operands.size}" }
    require(intersection(operands).isNotEmpty()) { "$name: no endpoint accepts every operand" }
}

class AndFilter(
    operands: List<VndbFilter>,
) : VndbFilter() {
    val operands: List<VndbFilter> = operands.toList()

    init {
        requireCombinable("AndFilter", this.operands)
    }

    override val endpoints: Set<VndbEndpoint> = intersection(this.operands)
    override val predicateCount: Int = this.operands.sumOf { it.predicateCount }

    override fun toJson(): JsonElement = JsonArray(listOf(JsonPrimitive("and")) + operands.map { it.toJson() })
}

class OrFilter(
    operands: List<VndbFilter>,
) : VndbFilter() {
    val operands: List<VndbFilter> = operands.toList()

    init {
        requireCombinable("OrFilter", this.operands)
    }

    override val endpoints: Set<VndbEndpoint> = intersection(this.operands)
    override val predicateCount: Int = this.operands.sumOf { it.predicateCount }

    override fun toJson(): JsonElement = JsonArray(listOf(JsonPrimitive("or")) + operands.map { it.toJson() })
}

/**
 * One [IdFilter] for one id, an [OrFilter] of [IdFilter] for 2 to [maxIds] ids (`API-CLI-9`). A caller passes
 * `VndbApi.settings().maxIdsInOr`.
 */
fun anyOfIds(
    ids: List<VnId>,
    maxIds: Int = VndbClientDefaults.MAX_IDS_IN_OR,
): VndbFilter {
    require(maxIds >= 1) { "maxIds must be at least 1, was $maxIds" }
    require(ids.isNotEmpty()) { "anyOfIds: no id was given" }
    require(ids.size <= maxIds) { "anyOfIds: at most $maxIds ids, got ${ids.size}" }
    return if (ids.size == 1) IdFilter(ids.single()) else OrFilter(ids.map(::IdFilter))
}
