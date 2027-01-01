package org.vndba.data.release.database

import org.vndba.data.release.model.Medium
import org.vndba.data.release.model.ReleaseImage
import org.vndba.data.release.model.ReleaseImageType
import org.vndba.data.release.model.ReleaseLanguage
import org.vndba.data.release.model.ReleaseMedium
import org.vndba.data.release.model.ReleaseProducer
import org.vndba.data.release.model.ReleaseType
import org.vndba.data.release.model.ReleaseVn
import org.vndba.data.release.model.Resolution
import org.vndba.data.release.model.VnRelease
import org.vndba.data.release.model.Voicing
import org.vndba.support.vndbmodel.ExtLink
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage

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
private val FULL_IMAGE =
    VnImage(
        id = "cv1",
        url = "https://example.invalid/i/1.jpg",
        thumbnail = "https://example.invalid/t/1.jpg",
        size = ImageSize(800, 600),
        thumbnailSize = ImageSize(256, 192),
        sexual = 0.5,
        violence = 1.0,
        votecount = 7,
    )
private val NULL_IMAGE = VnImage(null, null, null, null, null, null, null, null)

internal fun fullRelease(released: Released? = Released.FullDate(2004, 6, 25)) =
    VnRelease(
        id = ReleaseId(1),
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
        images = listOf(ReleaseImage(FULL_IMAGE, ReleaseImageType.Known.PackageFront, photo = true, VnId(4), listOf(Language.Known.Japanese))),
    )

internal fun nullRelease() =
    VnRelease(
        id = ReleaseId(1),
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
        images = listOf(ReleaseImage(NULL_IMAGE, null, null, null, emptyList())),
    )

internal fun emptyRelease() = nullRelease().copy(languages = emptyList(), media = emptyList(), vns = emptyList(), producers = emptyList(), extlinks = emptyList(), images = emptyList())
