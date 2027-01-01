package org.vndba.data.release.database

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.data.release.model.VnRelease

/**
 * `L3-I13`: model, record and JSON text lose nothing. The records are encoded and decoded as JSON text between the two
 * conversions, as the DataSource does.
 */
class ReleaseRecordMappersTest {
    private fun <R, T> roundTrip(
        model: T,
        serializer: KSerializer<R>,
        toRecord: (T) -> R,
        toModel: (R) -> T,
    ): T {
        val text = Json.encodeToString(serializer, toRecord(model))
        return toModel(Json.decodeFromString(serializer, text))
    }

    private fun releases(model: List<VnRelease>) = roundTrip(model, ListSerializer(VnReleaseRecord.serializer()), { list -> list.map { it.toRecord() } }, { list -> list.map { it.toModel() } })

    @Test
    fun aFilledReleaseRoundTrips() {
        assertEquals(listOf(fullRelease()), releases(listOf(fullRelease())))
    }

    @Test
    fun aReleaseWithEveryNullablePropertyNullRoundTrips() {
        assertEquals(listOf(nullRelease()), releases(listOf(nullRelease())))
    }

    @Test
    fun aReleaseWithEveryListEmptyRoundTrips() {
        assertEquals(listOf(emptyRelease()), releases(listOf(emptyRelease())))
    }

    @Test
    fun everyStateOfReleasedRoundTrips() {
        for (released in RELEASED_STATES) {
            assertEquals("release $released", listOf(fullRelease(released)), releases(listOf(fullRelease(released))))
        }
    }
}
