@file:Suppress("MatchingDeclarationName") // The file holds the mappers; `EntryRows` is only their result type.

package org.vndba.data.vnlist

import org.vndba.data.vnlist.model.ListSyncRecord
import org.vndba.data.vnlist.model.UlistEntry
import org.vndba.data.vnlist.model.UlistLabel
import org.vndba.data.vnlist.model.VnLabel
import org.vndba.data.vnlist.model.VnListCard
import org.vndba.data.vnlist.model.VnListEntry
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage
import org.vndba.support.vndbmodel.toRaw
import java.time.Instant

// The conversions between the models and the Room rows. Only `VnListDatabaseDataSource` calls them (ARCH-DATA-16).

/** The three kinds of rows that one entry of the list writes. */
internal class EntryRows(
    val vn: VnEntity,
    val entry: UlistEntity,
    val links: List<UlistLabelEntity>,
)

internal fun UlistEntry.toEntities(): EntryRows {
    val image = vn.image
    return EntryRows(
        vn =
            VnEntity(
                id = id.number,
                title = vn.title,
                alttitle = vn.alttitle,
                olang = vn.olang?.code,
                imageThumbnail = image?.thumbnail,
                imageWidth = image?.size?.width,
                imageHeight = image?.size?.height,
                imageSexual = image?.sexual,
                imageViolence = image?.violence,
                released = vn.released.toRaw(),
                length = vn.length,
                lengthMinutes = vn.lengthMinutes,
                lengthVotes = vn.lengthVotes,
                rating = vn.rating,
                votecount = vn.votecount,
            ),
        entry =
            UlistEntity(
                vnId = id.number,
                added = added.epochSecond,
                lastmod = lastmod.epochSecond,
                voted = voted?.epochSecond,
                vote = vote,
                notes = notes,
            ),
        links = labels.map { it.id }.distinct().map { UlistLabelEntity(vnId = id.number, labelId = it) },
    )
}

internal fun UlistLabel.toEntity(): LabelEntity = LabelEntity(id = id, isPrivate = isPrivate, label = label)

internal fun VnListRow.toCard(): VnListCard =
    VnListCard(
        id = VnId(id),
        title = title,
        alttitle = alttitle,
        olang = olang?.let(Language::of),
        image = image(),
        released = Released.parse(released),
        length = length,
        lengthMinutes = lengthMinutes,
        lengthVotes = lengthVotes,
        rating = rating,
        votecount = votecount,
        vote = vote,
        voted = voted?.let(Instant::ofEpochSecond),
        added = Instant.ofEpochSecond(added),
        lastmod = Instant.ofEpochSecond(lastmod),
        notes = notes,
        labels = labelIds.toLabels(),
    )

internal fun VnListEntryRow.toModel(): VnListEntry =
    VnListEntry(vote = vote, notes = notes, labels = labelIds.toLabels())

internal fun VnListLinkedEntryRow.toModel(): VnListEntry =
    VnListEntry(vote = vote, notes = notes, labels = labelIds.toLabels())

/** The image, or null when the five stored values are null. The size is null unless both dimensions are known. */
private fun VnListRow.image(): VnImage? =
    if (listOf(imageThumbnail, imageWidth, imageHeight, imageSexual, imageViolence).all { it == null }) {
        null
    } else {
        VnImage(
            id = null,
            url = null,
            thumbnail = imageThumbnail,
            size = if (imageWidth != null && imageHeight != null) ImageSize(imageWidth, imageHeight) else null,
            thumbnailSize = null,
            sexual = imageSexual,
            violence = imageViolence,
            votecount = null,
        )
    }

/** `"11,1,10,1"` gives the labels 1, 10 and 11: sorted, without duplicate. Null gives an empty list. */
private fun String?.toLabels(): List<LabelId> =
    this
        ?.split(',')
        ?.mapNotNull { it.toIntOrNull() }
        ?.distinct()
        ?.sorted()
        ?.map(LabelId::of)
        .orEmpty()

internal fun LabelRow.toModel(): VnLabel =
    VnLabel(id = LabelId.of(id), isPrivate = isPrivate, label = label, count = entryCount)

internal fun ListSyncEntity.toModel(): ListSyncRecord =
    ListSyncRecord(
        ownerId = ownerId,
        listRead = listRead,
        watermark = watermark,
        fullReadStartedAt = fullReadStartedAt,
        fullReadCursor = fullReadCursor?.let(::VnId),
        fullReadAt = fullReadAt,
        syncedAt = syncedAt,
    )

internal fun ListSyncRecord.toEntity(): ListSyncEntity =
    ListSyncEntity(
        id = LIST_SYNC_ROW_ID,
        ownerId = ownerId,
        listRead = listRead,
        watermark = watermark,
        fullReadStartedAt = fullReadStartedAt,
        fullReadCursor = fullReadCursor?.number,
        fullReadAt = fullReadAt,
        syncedAt = syncedAt,
    )
