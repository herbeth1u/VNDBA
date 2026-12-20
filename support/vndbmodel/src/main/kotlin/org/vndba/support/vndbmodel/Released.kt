package org.vndba.support.vndbmodel

import java.time.DateTimeException
import java.time.LocalDate

private val RELEASED_PATTERN = Regex("([0-9]{4})(?:-([0-9]{2})(?:-([0-9]{2}))?)?")
private const val MONTHS_IN_A_YEAR = 12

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
        fun parse(raw: String?): Released? {
            if (raw == null || raw.isBlank()) return null
            if (raw == "TBA") return Tba
            val groups = RELEASED_PATTERN.matchEntire(raw)?.groupValues ?: return Unrecognised(raw)
            val year = groups[1].toInt()
            val month = groups[2].toIntOrNull()
            val day = groups[3].toIntOrNull()
            return when {
                year < 1 -> Unrecognised(raw)
                month == null -> YearOnly(year)
                day == null -> if (month in 1..MONTHS_IN_A_YEAR) YearAndMonth(year, month) else Unrecognised(raw)
                else -> fullDateOrNull(year, month, day) ?: Unrecognised(raw)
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
