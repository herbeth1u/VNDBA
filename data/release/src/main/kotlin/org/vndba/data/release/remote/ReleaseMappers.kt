package org.vndba.data.release.remote

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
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
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnImage
import org.vndba.support.vndbmodel.nullIfBlank
import org.vndba.support.vndbmodel.sizeOf
import org.vndba.support.vndbmodel.toModel

private const val PAIR_SIZE = 2

internal fun ReleaseDto.toModel(): VnRelease =
    VnRelease(
        id = id,
        title = title,
        alttitle = alttitle.nullIfBlank(),
        languages = languages.map { it.toModel() },
        platforms = platforms.map(Platform::of),
        media = media.map { it.toModel() },
        released = Released.parse(released),
        minage = minage,
        patch = patch,
        freeware = freeware,
        uncensored = uncensored,
        official = official,
        hasEro = hasEro,
        voiced = voiced?.let(Voicing::of),
        resolution = resolutionOf(resolution),
        engine = engine,
        gtin = gtin,
        catalog = catalog,
        notes = notes,
        vns = vns.map { it.toModel() },
        producers = producers.map { it.toModel() },
        extlinks = extlinks.map { it.toModel() },
        images = images.map { it.toModel() },
    )

internal fun ReleaseLanguageDto.toModel(): ReleaseLanguage =
    ReleaseLanguage(lang = Language.of(lang), title = title, latin = latin.nullIfBlank(), mtl = mtl, main = main)

internal fun ReleaseMediumDto.toModel(): ReleaseMedium = ReleaseMedium(medium = Medium.of(medium), qty = qty)

internal fun ReleaseVnDto.toModel(): ReleaseVn = ReleaseVn(id = id, rtype = rtype?.let(ReleaseType::of))

internal fun ReleaseProducerDto.toModel(): ReleaseProducer =
    ReleaseProducer(id = id, name = name, original = original, developer = developer, publisher = publisher)

internal fun ReleaseImageDto.toModel(): ReleaseImage =
    ReleaseImage(
        image =
            VnImage(
                id = id,
                url = url,
                thumbnail = thumbnail,
                size = sizeOf(dims),
                thumbnailSize = sizeOf(thumbnailDims),
                sexual = sexual,
                violence = violence,
                votecount = votecount,
            ),
        type = type?.let(ReleaseImageType::of),
        photo = photo,
        vn = vn,
        languages = languages.map(Language::of),
    )

/** A list of exactly two JSON integers gives the size; a text, another count or a decimal gives null. */
private fun resolutionOf(element: JsonElement?): Resolution? {
    val pair = (element as? JsonArray)?.takeIf { it.size == PAIR_SIZE } ?: return null
    val width = pair[0].intOrNull()
    val height = pair[1].intOrNull()
    return if (width != null && height != null) Resolution(width = width, height = height) else null
}

/** The value of a JSON number that is an integer; null for a text, a decimal, a null and any other element. */
private fun JsonElement.intOrNull(): Int? = (this as? JsonPrimitive)?.takeIf { !it.isString }?.content?.toIntOrNull()
