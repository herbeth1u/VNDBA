package org.vndba.core.common

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

class InstantFormatTest {
    private val now = Instant.parse("2026-12-03T14:32:00Z")

    @Test
    fun theDateIsShownOnlyForAnotherDay() {
        val rows =
            listOf(
                "2026-12-03T14:32:00Z" to "14:32",
                "2026-12-03T00:00:00Z" to "00:00",
                "2026-12-03T23:59:59Z" to "23:59",
                "2026-12-02T23:59:59Z" to "2 Dec 2026, 23:59",
                "2026-12-04T00:00:00Z" to "4 Dec 2026, 00:00",
                "2025-12-03T09:05:00Z" to "3 Dec 2025, 09:05",
            )
        val defaultLocale = Locale.getDefault()
        try {
            for (locale in listOf(Locale.ENGLISH, Locale.FRANCE)) {
                Locale.setDefault(locale)
                for ((instant, expected) in rows) {
                    assertEquals("$instant in $locale", expected, Instant.parse(instant).formatTimeOrDateTime(now, ZoneOffset.UTC))
                }
            }
        } finally {
            Locale.setDefault(defaultLocale)
        }

        // 14:59 and 15:01 are the same day in UTC. In Tokyo, 9 hours ahead, midnight is between them.
        val before = Instant.parse("2026-12-03T14:59:00Z")
        val after = Instant.parse("2026-12-03T15:01:00Z")
        assertEquals("14:59", before.formatTimeOrDateTime(after, ZoneOffset.UTC))
        assertEquals("3 Dec 2026, 23:59", before.formatTimeOrDateTime(after, ZoneId.of("Asia/Tokyo")))
    }
}
