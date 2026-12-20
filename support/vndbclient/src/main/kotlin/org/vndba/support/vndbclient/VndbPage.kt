package org.vndba.support.vndbclient

import kotlinx.serialization.Serializable
import org.vndba.support.vndbmodel.Page

/** One page of a query. `count` is carried by no query of 5.0.0 (`API-PIT-22`), so it is never read. */
@Serializable
data class VndbPage<T>(
    val results: List<T> = emptyList(),
    val more: Boolean = false,
    val count: Int? = null,
)

/** `Page(results.map(transform), more)`. Used by the Repositories. */
fun <D, M> VndbPage<D>.toPage(transform: (D) -> M): Page<M> = Page(items = results.map(transform), hasMore = more)
