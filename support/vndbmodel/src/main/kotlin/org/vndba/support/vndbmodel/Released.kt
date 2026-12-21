package org.vndba.support.vndbmodel

import java.time.DateTimeException
import java.time.LocalDate

private val RELEASED_PATTERN = Regex("([0-9]{4})(?:-([0-9]{2})(?:-([0-9]{2}))?)?")
private const val MONTHS_IN_A_YEAR = 12
private const val YEAR_GROUP = 1
private const val MONTH_GROUP = 2
private const val DAY_GROUP = 3

/** The release date of a VN, in the five states of `API-PIT-3`. */
sealed interface Released {
    data object Tba : Released

    data class YearOnly(
        val year: Int,
    ) : Released

    data class YearAndMonth(
        val year: Int,
        val month: Int,
    ) : Released

    data class FullDate(
        val year: Int,
        val month: Int,
        val day: Int,
    ) : Released

    data class Unrecognised(
        val raw: String,
    ) : Released

    companion object {
        /** null for a null or blank input; the five states of `API-PIT-3` otherwise. Never throws. */
        fun parse(raw: String?): Released? =
            when {
                raw == null || raw.isBlank() -> null
                raw == "TBA" -> Tba
                else -> parseDigits(raw) ?: Unrecognised(raw)
            }

        /** The year, year and month, or full date written with ASCII digits, or null for any other shape. */
        private fun parseDigits(raw: String): Released? {
            val groups = RELEASED_PATTERN.matchEntire(raw)?.groupValues
            val year = groups?.get(YEAR_GROUP)?.toInt()
            val month = groups?.get(MONTH_GROUP)?.toIntOrNull()
            val day = groups?.get(DAY_GROUP)?.toIntOrNull()
            return when {
                year == null || year < 1 -> null
                month == null -> YearOnly(year)
                day == null -> if (month in 1..MONTHS_IN_A_YEAR) YearAndMonth(year, month) else null
                else -> fullDateOrNull(year, month, day)
            }
        }

        private fun fullDateOrNull(
            year: Int,
            month: Int,
            day: Int,
        ): FullDate? =
            try {
                LocalDate.of(year, month, day)
                FullDate(year, month, day)
            } catch (_: DateTimeException) {
                null
            }
    }
}

private const val YEAR_DIGITS = 4
private const val TWO_DIGITS = 2

private fun Int.padded(digits: Int): String = toString().padStart(digits, '0')

/**
 * The canonical text of a release date, the inverse of [Released.parse]: `TBA`, `YYYY`, `YYYY-MM` or `YYYY-MM-DD`,
 * each number padded with zeros, and the raw text of an [Released.Unrecognised]. Null for null.
 */
fun Released?.toRaw(): String? =
    when (this) {
        null -> null
        Released.Tba -> "TBA"
        is Released.YearOnly -> year.padded(YEAR_DIGITS)
        is Released.YearAndMonth -> "${year.padded(YEAR_DIGITS)}-${month.padded(TWO_DIGITS)}"
        is Released.FullDate -> "${year.padded(YEAR_DIGITS)}-${month.padded(TWO_DIGITS)}-${day.padded(TWO_DIGITS)}"
        is Released.Unrecognised -> raw
    }
