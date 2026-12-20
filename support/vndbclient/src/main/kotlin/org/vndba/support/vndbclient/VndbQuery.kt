// The six members of a query are the six members of the body (`Query body`): the signatures are fixed by the contract.
@file:Suppress("LongParameterList")

package org.vndba.support.vndbclient

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * One query of `POST /vn`, `/character`, `/release` or `/ulist`. A query that the API rejects cannot be built
 * (`L2-I6`): the checks of [init] run in this order and the first failing one wins. The upper limits of `results` and
 * of the predicates are settings, checked by [VndbApi] at send time.
 */
class VndbQuery internal constructor(
    val endpoint: VndbEndpoint,
    val fields: FieldSet,
    val filters: VndbFilter?,
    val sortKey: String,
    val reverse: Boolean,
    val results: Int,
    val page: Int,
) {
    init {
        require(results >= 1) { "results must be at least 1, was $results" }
        require(page >= 1) { "page must be at least 1, was $page" }
        require(filters == null || endpoint in filters.endpoints) { "The filter is not accepted by ${endpoint.path}" }
        require(sortKey != SEARCH_RANK_KEY || hasOneSearchFilter(filters)) {
            "The sort searchrank needs exactly one search filter"
        }
    }

    fun withPage(page: Int): VndbQuery = VndbQuery(endpoint, fields, filters, sortKey, reverse, results, page)

    /** The six members, always, in this order (`Query body`). No other member is ever sent (`API-PIT-22`). */
    fun toJson(): JsonObject =
        JsonObject(
            linkedMapOf(
                "filters" to (filters?.toJson() ?: JsonArray(emptyList())),
                "fields" to JsonPrimitive(fields.value),
                "sort" to JsonPrimitive(sortKey),
                "reverse" to JsonPrimitive(reverse),
                "results" to JsonPrimitive(results),
                "page" to JsonPrimitive(page),
            ),
        )

    internal val predicateCount: Int get() = filters?.predicateCount ?: 0
}

/** `API-PIT-17`: a search filter, or an `and` that holds exactly one search filter among its direct operands. */
private fun hasOneSearchFilter(filter: VndbFilter?): Boolean =
    when (filter) {
        is SearchFilter -> true
        is AndFilter -> filter.operands.count { it is SearchFilter } == 1
        else -> false
    }

fun vnQuery(
    fields: FieldSet,
    filters: VndbFilter? = null,
    sort: VnSort = VnSort.Id,
    reverse: Boolean = false,
    results: Int = 10,
    page: Int = 1,
): VndbQuery = VndbQuery(VndbEndpoint.Vn, fields, filters, sort.key, reverse, results, page)

fun ulistQuery(
    fields: FieldSet,
    filters: VndbFilter? = null,
    sort: UlistSort = UlistSort.Id,
    reverse: Boolean = false,
    results: Int = 10,
    page: Int = 1,
): VndbQuery = VndbQuery(VndbEndpoint.Ulist, fields, filters, sort.key, reverse, results, page)

fun releaseQuery(
    fields: FieldSet,
    filters: VndbFilter? = null,
    sort: ReleaseSort = ReleaseSort.Id,
    reverse: Boolean = false,
    results: Int = 10,
    page: Int = 1,
): VndbQuery = VndbQuery(VndbEndpoint.Release, fields, filters, sort.key, reverse, results, page)

fun characterQuery(
    fields: FieldSet,
    filters: VndbFilter? = null,
    sort: CharacterSort = CharacterSort.Id,
    reverse: Boolean = false,
    results: Int = 10,
    page: Int = 1,
): VndbQuery = VndbQuery(VndbEndpoint.Character, fields, filters, sort.key, reverse, results, page)
