package org.vndba.support.vndbmodel

/**
 * The value of a filter on the release date. It lives in this module, and not in the client, because a Repository
 * takes it as a parameter and a feature must be able to name it (`L2-I15`).
 */
sealed interface ReleasedFilterValue {
    /** `YYYY`, `YYYY-MM` or `YYYY-MM-DD`, valid by [Released.parse] and not `TBA`. */
    class OfDate(
        val value: String,
    ) : ReleasedFilterValue {
        init {
            val parsed = Released.parse(value)
            require(parsed is Released.YearOnly || parsed is Released.YearAndMonth || parsed is Released.FullDate) {
                "Not a release date: ${value.take(MAX_ECHOED_CHARS)}"
            }
        }
    }

    data object Today : ReleasedFilterValue

    data object Unknown : ReleasedFilterValue
}

private const val MAX_ECHOED_CHARS = 40
