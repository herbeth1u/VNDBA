package org.vndba.data.vnlist

import org.vndba.data.vnlist.model.UlistEntry
import org.vndba.data.vnlist.model.UlistEntryLabel
import org.vndba.data.vnlist.model.UlistVn
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage
import java.time.Instant

private val WORDS = listOf("Kanojo", "Tokyo", "Sakura", "Hoshi", "Kaze", "Natsu", "Yume", "Tsuki", "Ookami", "Akai")
private val KANA_TITLES = listOf("桜の季節", "星空のメロディ", "夏の終わり", "月と狼", "風の記憶")

/** One entry of the synthetic list: 13 values on the card, two labels, and a vote on a third of the entries. */
fun syntheticEntry(i: Int): UlistEntry =
    UlistEntry(
        id = VnId(i),
        added = Instant.ofEpochSecond(1_600_000_000L + i),
        lastmod = Instant.ofEpochSecond(1_650_000_000L + i),
        voted = if (i % 3 == 0) Instant.ofEpochSecond(1_640_000_000L + i) else null,
        vote = if (i % 3 == 0) 10 + i % 91 else null,
        notes = if (i % 7 == 0) "note $i" else null,
        labels = listOf(UlistEntryLabel(1 + i % 4, null), UlistEntryLabel(10 + i % 5, null)),
        vn =
            UlistVn(
                title = "${WORDS[i % WORDS.size]} ${WORDS[(i / 10) % WORDS.size]} $i",
                alttitle = if (i % 2 == 0) KANA_TITLES[i % KANA_TITLES.size] + i else null,
                titles = emptyList(),
                olang = Language.Known.Japanese,
                image =
                    VnImage(
                        id = "cv$i",
                        url = null,
                        thumbnail = "https://example.invalid/t/$i.jpg",
                        size = ImageSize(256, 384),
                        thumbnailSize = null,
                        sexual = 0.0,
                        violence = 0.1,
                        votecount = 3,
                    ),
                released =
                    when (i % 5) {
                        0 -> Released.FullDate(2000 + i % 25, 1 + i % 12, 1 + i % 28)
                        1 -> Released.YearAndMonth(2000 + i % 25, 1 + i % 12)
                        2 -> Released.YearOnly(2000 + i % 25)
                        3 -> Released.Tba
                        else -> null
                    },
                length = if (i % 4 == 0) null else 1 + i % 5,
                lengthMinutes = if (i % 2 == 0) 30 * (i % 120) else null,
                lengthVotes = i % 50,
                rating = if (i % 6 == 0) null else 50.0 + i % 50,
                votecount = i % 1000,
            ),
    )

fun syntheticEntries(count: Int): List<UlistEntry> = (1..count).map(::syntheticEntry)
