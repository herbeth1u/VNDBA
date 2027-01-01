package org.vndba.data.release

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.data.release.model.ReleaseImage
import org.vndba.data.release.model.ReleaseImageType
import org.vndba.data.release.model.Resolution
import org.vndba.data.release.remote.ReleaseDto
import org.vndba.data.release.remote.ReleaseImageDto
import org.vndba.data.release.remote.ReleaseLanguageDto
import org.vndba.data.release.remote.toModel
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage

class ReleaseMappingTest {
    private fun release(resolution: JsonElement?) = ReleaseDto(id = ReleaseId(1), title = "T", resolution = resolution)

    @Test
    fun resolutionIsMappedOnlyForTwoIntegers() {
        fun resolution(element: JsonElement?) = release(element).toModel().resolution

        assertEquals(Resolution(1280, 720), resolution(JsonArray(listOf(JsonPrimitive(1280), JsonPrimitive(720)))))
        assertNull(resolution(JsonArray(listOf(JsonPrimitive(1280)))))
        assertNull(resolution(JsonArray(listOf(JsonPrimitive(1280), JsonPrimitive(720), JsonPrimitive(1)))))
        assertNull(resolution(JsonArray(listOf(JsonPrimitive("a"), JsonPrimitive("b")))))
        assertNull(resolution(JsonArray(listOf(JsonPrimitive(1280.5), JsonPrimitive(720)))))
        assertNull(resolution(JsonArray(listOf(JsonPrimitive("1280"), JsonPrimitive("720")))))
        assertNull(resolution(JsonPrimitive("non-standard")))
        assertNull(resolution(JsonObject(emptyMap())))
        assertNull(resolution(JsonNull))
        assertNull(resolution(null))
    }

    @Test
    fun blankLatinAndAlttitleBecomeNull() {
        val release = ReleaseDto(id = ReleaseId(1), title = "T", alttitle = " ", languages = listOf(ReleaseLanguageDto("en", latin = " "))).toModel()

        assertNull(release.alttitle)
        assertNull(release.languages.single().latin)
        assertEquals("kept", ReleaseLanguageDto("en", latin = "kept").toModel().latin)
    }

    @Test
    fun theImagesOfARelease() {
        val dto =
            ReleaseImageDto(
                id = "cv1",
                url = "u",
                thumbnail = "t",
                dims = listOf(389, 560),
                thumbnailDims = listOf(256, 369),
                sexual = 1.75,
                violence = 0.0,
                votecount = 9,
                type = "pkgfront",
                photo = true,
                vn = VnId(4),
                languages = listOf("ja", "zzz"),
            )
        val full =
            ReleaseImage(
                VnImage("cv1", "u", "t", ImageSize(389, 560), ImageSize(256, 369), 1.75, 0.0, 9),
                ReleaseImageType.Known.PackageFront,
                photo = true,
                vn = VnId(4),
                languages = listOf(Language.Known.Japanese, Language.of("zzz")),
            )
        val empty = ReleaseImage(VnImage(null, null, null, null, null, null, null, null), null, null, null, emptyList())

        assertEquals(listOf(full, empty), release(null).copy(images = listOf(dto, ReleaseImageDto())).toModel().images)
        assertEquals(emptyList<ReleaseImage>(), release(null).toModel().images)
        assertNull(
            "one dimension is no size",
            dto
                .copy(dims = listOf(389))
                .toModel()
                .image.size,
        )
    }

    @Test
    fun releasedIsParsed() {
        assertEquals(Released.FullDate(2020, 5, 17), release(null).copy(released = "2020-05-17").toModel().released)
        assertNull(release(null).toModel().released)
    }
}
