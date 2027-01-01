package org.vndba.domain.vnformatting

import kotlinx.collections.immutable.persistentListOf
import org.vndba.domain.designsystem.message.UiText
import org.vndba.support.vndbmodel.Released

private const val DAYS_IN_A_MONTH = 31

private val MONTH_IDS =
    listOf(
        R.string.vnformatting_month_1,
        R.string.vnformatting_month_2,
        R.string.vnformatting_month_3,
        R.string.vnformatting_month_4,
        R.string.vnformatting_month_5,
        R.string.vnformatting_month_6,
        R.string.vnformatting_month_7,
        R.string.vnformatting_month_8,
        R.string.vnformatting_month_9,
        R.string.vnformatting_month_10,
        R.string.vnformatting_month_11,
        R.string.vnformatting_month_12,
    )

/** The year or "TBA". Null for a date that the app does not understand. */
fun Released.yearText(): UiText? =
    when (this) {
        is Released.Unrecognised -> null
        Released.Tba -> UiText.Resource(R.string.vnformatting_release_tba)
        is Released.YearOnly -> UiText.Plain("$year")
        is Released.YearAndMonth -> UiText.Plain("$year")
        is Released.FullDate -> UiText.Plain("$year")
    }

/** "28 April 2004", "April 2004", "2004" or "TBA". Null for a date that the app does not understand. */
fun Released.dateText(): UiText? =
    when (this) {
        is Released.YearAndMonth -> withYear(dayMonthText(month, day = null), year)
        is Released.FullDate -> withYear(dayMonthText(month, day), year)
        else -> yearText()
    }

private fun withYear(
    dayMonth: UiText?,
    year: Int,
): UiText {
    val yearText = UiText.Plain("$year")
    if (dayMonth == null) return yearText
    return UiText.Composed(R.string.vnformatting_month_year, persistentListOf(dayMonth, yearText))
}

/** "13 May", or "May" without a day from 1 to 31. Null for a month outside 1 to 12. */
fun dayMonthText(
    month: Int,
    day: Int?,
): UiText? {
    val monthText = MONTH_IDS.getOrNull(month - 1)?.let { UiText.Resource(it) }
    if (monthText == null || day == null || day !in 1..DAYS_IN_A_MONTH) return monthText
    return UiText.Composed(R.string.vnformatting_day_month, persistentListOf(UiText.Plain("$day"), monthText))
}
