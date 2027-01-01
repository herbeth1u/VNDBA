package org.vndba.data.release

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.data.release.model.Resolution
import org.vndba.data.release.remote.ReleaseDto
import org.vndba.data.release.remote.ReleaseLanguageDto
import org.vndba.data.release.remote.toModel
import org.vndba.support.vndbmodel.Released

class ReleaseMappingTest {
    private fun release(resolution: JsonElement?) = ReleaseDto(id = "r1", title = "T", resolution = resolution)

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
        val release = ReleaseDto(id = "r1", title = "T", alttitle = " ", languages = listOf(ReleaseLanguageDto("en", latin = " "))).toModel()

        assertNull(release.alttitle)
        assertNull(release.languages.single().latin)
        assertEquals("kept", ReleaseLanguageDto("en", latin = "kept").toModel().latin)
    }

    @Test
    fun releasedIsParsed() {
        assertEquals(Released.FullDate(2020, 5, 17), release(null).copy(released = "2020-05-17").toModel().released)
        assertNull(release(null).toModel().released)
    }
}
