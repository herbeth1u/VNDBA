package org.vndba.data.release.database

import org.vndba.data.release.model.Medium
import org.vndba.data.release.model.ReleaseLanguage
import org.vndba.data.release.model.ReleaseMedium
import org.vndba.data.release.model.ReleaseProducer
import org.vndba.data.release.model.ReleaseType
import org.vndba.data.release.model.ReleaseVn
import org.vndba.data.release.model.Resolution
import org.vndba.data.release.model.VnRelease
import org.vndba.data.release.model.Voicing
import org.vndba.support.vndbmodel.ExtLink
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId

// Models for the tests of the records: every property filled, every nullable property null, every list empty.

/** The five states of `Released` and null (`API-PIT-3`). */
internal val RELEASED_STATES: List<Released?> =
    listOf(
        Released.Tba,
        Released.YearOnly(999),
        Released.YearAndMonth(2022, 12),
        Released.FullDate(2022, 12, 31),
        Released.Unrecognised("unknown-date"),
        null,
    )

private val FULL_LINK = ExtLink("https://example.invalid/l", "Label", "name", "123")
private val NULL_LINK = ExtLink("https://example.invalid/l", null, null, null)

internal fun fullRelease(released: Released? = Released.FullDate(2004, 6, 25)) =
    VnRelease(
        id = "r1",
        title = "CLANNAD",
        alttitle = "クラナド",
        languages = listOf(ReleaseLanguage(Language.Known.Japanese, "クラナド", "Clannad", mtl = false, main = true)),
        platforms = listOf(Platform.Known.Windows, Platform.Unrecognised("abc")),
        media = listOf(ReleaseMedium(Medium.Known.Dvd, 2)),
        released = released,
        minage = 18,
        patch = false,
        freeware = false,
        uncensored = true,
        official = true,
        hasEro = true,
        voiced = Voicing.Known.FullyVoiced,
        resolution = Resolution(1280, 720),
        engine = "Engine",
        gtin = "4988000000000",
        catalog = "KEY-1",
        notes = "A note.",
        vns = listOf(ReleaseVn(VnId(4), ReleaseType.Known.Complete)),
        producers = listOf(ReleaseProducer("p1", "Key", "キー", developer = true, publisher = true)),
        extlinks = listOf(FULL_LINK),
    )

internal fun nullRelease() =
    VnRelease(
        id = "r1",
        title = "CLANNAD",
        alttitle = null,
        languages = listOf(ReleaseLanguage(Language.Known.Japanese, null, null, null, null)),
        platforms = emptyList(),
        media = listOf(ReleaseMedium(Medium.Known.Dvd, null)),
        released = null,
        minage = null,
        patch = null,
        freeware = null,
        uncensored = null,
        official = null,
        hasEro = null,
        voiced = null,
        resolution = null,
        engine = null,
        gtin = null,
        catalog = null,
        notes = null,
        vns = listOf(ReleaseVn(VnId(4), null)),
        producers = listOf(ReleaseProducer("p1", null, null, null, null)),
        extlinks = listOf(NULL_LINK),
    )

internal fun emptyRelease() = nullRelease().copy(languages = emptyList(), media = emptyList(), vns = emptyList(), producers = emptyList(), extlinks = emptyList())
