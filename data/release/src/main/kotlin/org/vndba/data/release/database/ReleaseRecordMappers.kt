@file:Suppress("TooManyFunctions") // Two conversions for each record: the list is the contract.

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
import org.vndba.support.vndbmodel.toRaw

// Model <-> record, for the classes of `ReleaseRecords.kt`. Same members, same order. An identifier goes through its
// number (`VnId(number)` checks it, and an invalid number makes the row corrupt), and `Released` through its
// canonical text (`toRaw()` and `Released.parse`).

internal fun ExtLink.toRecord() = ExtLinkRecord(url, label, name, id)

internal fun ExtLinkRecord.toModel() = ExtLink(url, label, name, id)

private fun String?.toReleased(): Released? = this?.let(Released::parse)

internal fun Resolution.toRecord() = ResolutionRecord(width, height)

internal fun ResolutionRecord.toModel() = Resolution(width, height)

internal fun VnRelease.toRecord() =
    VnReleaseRecord(
        id = id.number,
        title = title,
        alttitle = alttitle,
        languages = languages.map { it.toRecord() },
        platforms = platforms.map { it.code },
        media = media.map { it.toRecord() },
        released = released.toRaw(),
        minage = minage,
        patch = patch,
        freeware = freeware,
        uncensored = uncensored,
        official = official,
        hasEro = hasEro,
        voiced = voiced?.code,
        resolution = resolution?.toRecord(),
        engine = engine,
        gtin = gtin,
        catalog = catalog,
        notes = notes,
        vns = vns.map { it.toRecord() },
        producers = producers.map { it.toRecord() },
        extlinks = extlinks.map { it.toRecord() },
        images = images.map { it.toRecord() },
    )

internal fun VnReleaseRecord.toModel() =
    VnRelease(
        id = ReleaseId(id),
        title = title,
        alttitle = alttitle,
        languages = languages.map { it.toModel() },
        platforms = platforms.map(Platform::of),
        media = media.map { it.toModel() },
        released = released.toReleased(),
        minage = minage,
        patch = patch,
        freeware = freeware,
        uncensored = uncensored,
        official = official,
        hasEro = hasEro,
        voiced = voiced?.let(Voicing::of),
        resolution = resolution?.toModel(),
        engine = engine,
        gtin = gtin,
        catalog = catalog,
        notes = notes,
        vns = vns.map { it.toModel() },
        producers = producers.map { it.toModel() },
        extlinks = extlinks.map { it.toModel() },
        images = images.map { it.toModel() },
    )

internal fun ReleaseLanguage.toRecord() = ReleaseLanguageRecord(lang.code, title, latin, mtl, main)

internal fun ReleaseLanguageRecord.toModel() = ReleaseLanguage(Language.of(lang), title, latin, mtl, main)

internal fun ReleaseMedium.toRecord() = ReleaseMediumRecord(medium.code, qty)

internal fun ReleaseMediumRecord.toModel() = ReleaseMedium(Medium.of(medium), qty)

internal fun ReleaseVn.toRecord() = ReleaseVnRecord(id.number, rtype?.code)

internal fun ReleaseVnRecord.toModel() = ReleaseVn(VnId(id), rtype?.let(ReleaseType::of))

internal fun ReleaseProducer.toRecord() = ReleaseProducerRecord(id, name, original, developer, publisher)

internal fun ReleaseProducerRecord.toModel() = ReleaseProducer(id, name, original, developer, publisher)

internal fun ReleaseImage.toRecord() =
    ReleaseImageRecord(image.toRecord(), type?.code, photo, vn?.number, languages.map { it.code })

internal fun ReleaseImageRecord.toModel() =
    ReleaseImage(image.toModel(), type?.let(ReleaseImageType::of), photo, vn?.let(::VnId), languages.map(Language::of))

internal fun VnImage.toRecord() =
    VnImageRecord(id, url, thumbnail, size?.toRecord(), thumbnailSize?.toRecord(), sexual, violence, votecount)

internal fun VnImageRecord.toModel() =
    VnImage(id, url, thumbnail, size?.toModel(), thumbnailSize?.toModel(), sexual, violence, votecount)

internal fun ImageSize.toRecord() = ImageSizeRecord(width, height)

internal fun ImageSizeRecord.toModel() = ImageSize(width, height)
