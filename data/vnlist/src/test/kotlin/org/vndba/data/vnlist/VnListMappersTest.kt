package org.vndba.data.vnlist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.data.vnlist.model.UlistEntryLabel
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage
import java.time.Instant

class VnListMappersTest {
    private val base =
        VnListRow(
            id = 17,
            title = "Title",
            alttitle = null,
            olang = "ja",
            imageThumbnail = null,
            imageWidth = null,
            imageHeight = null,
            imageSexual = null,
            imageViolence = null,
            released = null,
            length = 3,
            lengthMinutes = 700,
            lengthVotes = 12,
            rating = 82.5,
            votecount = 100,
            vote = 90,
            voted = 1_640_000_000,
            added = 1_600_000_000,
            lastmod = 1_650_000_000,
            notes = "n",
            labelIds = null,
        )

    @Test
    fun aFullImageIsReadBack() {
        val image =
            base
                .copy(imageThumbnail = "t.jpg", imageWidth = 256, imageHeight = 384, imageSexual = 0.5, imageViolence = 1.5)
                .toCard()
                .image

        assertEquals(VnImage(null, null, "t.jpg", ImageSize(256, 384), null, 0.5, 1.5, null), image)
    }

    @Test
    fun anImageWithoutDimensionsHasNoSize() {
        val image = base.copy(imageThumbnail = "t.jpg", imageWidth = 256).toCard().image

        assertEquals(VnImage(null, null, "t.jpg", null, null, null, null, null), image)
    }

    @Test
    fun anImageWithOnlySexualIsKept() {
        val image = base.copy(imageSexual = 0.25).toCard().image

        assertEquals(VnImage(null, null, null, null, null, 0.25, null, null), image)
    }

    @Test
    fun noStoredImageValueGivesNoImage() {
        assertNull(base.toCard().image)
    }

    @Test
    fun theLabelIdsAreSortedWithoutDuplicate() {
        assertEquals(listOf(LabelId.BuiltIn.Playing, LabelId.Custom(10), LabelId.Custom(11)), base.copy(labelIds = "11,1,10,1").toCard().labels)
        assertEquals(emptyList<LabelId>(), base.copy(labelIds = null).toCard().labels)
    }

    @Test
    fun theValuesAreConvertedToModels() {
        val card = base.copy(released = "2022-12").toCard()

        assertEquals(VnId(17), card.id)
        assertEquals(Released.YearAndMonth(2022, 12), card.released)
        assertEquals(Instant.ofEpochSecond(1_640_000_000), card.voted)
        assertEquals(Instant.ofEpochSecond(1_600_000_000), card.added)
        assertEquals(Instant.ofEpochSecond(1_650_000_000), card.lastmod)
    }

    @Test
    fun anEntryWithARepeatedLabelIdGivesOneLinkPerDistinctId() {
        val entry = syntheticEntry(5).copy(labels = listOf(UlistEntryLabel(1, null), UlistEntryLabel(10, "x"), UlistEntryLabel(1, null)))

        val rows = entry.toEntities()

        assertEquals(listOf(UlistLabelEntity(5, 1), UlistLabelEntity(5, 10)), rows.links)
    }

    @Test
    fun anEntryIsWrittenAsItsThreeKindsOfRows() {
        val entry = syntheticEntry(5)

        val rows = entry.toEntities()

        assertEquals(5, rows.vn.id)
        assertEquals(entry.vn.title, rows.vn.title)
        assertEquals(entry.vn.image?.thumbnail, rows.vn.imageThumbnail)
        assertEquals(256, rows.vn.imageWidth)
        assertEquals(384, rows.vn.imageHeight)
        assertEquals(entry.added.epochSecond, rows.entry.added)
        assertEquals(entry.lastmod.epochSecond, rows.entry.lastmod)
        assertEquals(5, rows.entry.vnId)
    }
}
