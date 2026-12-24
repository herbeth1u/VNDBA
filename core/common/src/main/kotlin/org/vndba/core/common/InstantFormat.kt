package org.vndba.core.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Always in English, whatever the default locale is.
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private val dateTimeFormat = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH)

/**
 * The time of this instant in [zone], for example "14:32", with its date when it is not the one of [now], for example
 * "3 Dec 2026, 09:05". The text is in English.
 */
fun Instant.formatTimeOrDateTime(
    now: Instant,
    zone: ZoneId,
): String {
    val local = atZone(zone)
    val isToday = local.toLocalDate() == now.atZone(zone).toLocalDate()
    return local.format(if (isToday) timeFormat else dateTimeFormat)
}
