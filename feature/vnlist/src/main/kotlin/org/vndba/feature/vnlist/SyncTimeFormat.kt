package org.vndba.feature.vnlist

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// The UI is English only (PROD-5), whatever the locale of the device is.
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private val dateTimeFormat = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH)

/** The time of [syncedAt] in [zone], for example "14:32", with its date when it is not the one of [now]. */
internal fun formatSyncTime(
    syncedAt: Instant,
    now: Instant,
    zone: ZoneId,
): String {
    val synced = syncedAt.atZone(zone)
    val isToday = synced.toLocalDate() == now.atZone(zone).toLocalDate()
    return synced.format(if (isToday) timeFormat else dateTimeFormat)
}
