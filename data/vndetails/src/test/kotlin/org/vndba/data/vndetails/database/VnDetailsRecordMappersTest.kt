package org.vndba.data.vndetails.database

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.data.vndetails.model.VnCharacter
import org.vndba.data.vndetails.model.VnDetails
import org.vndba.data.vndetails.model.VnRelease
import org.vndba.support.vndbmodel.VnId

/**
 * `L3-I13`: model, record and JSON text lose nothing. The records are encoded and decoded as JSON text between the two
 * conversions, as the DataSource does. The 27 records are covered by the three roots: a filled model, a model whose
 * nullable properties are all null, and a model whose lists are all empty.
 */
class VnDetailsRecordMappersTest {
    private fun <R, T> roundTrip(
        model: T,
        serializer: KSerializer<R>,
        toRecord: (T) -> R,
        toModel: (R) -> T,
    ): T {
        val text = Json.encodeToString(serializer, toRecord(model))
        return toModel(Json.decodeFromString(serializer, text))
    }

    private fun details(model: VnDetails) = roundTrip(model, VnDetailsRecord.serializer(), { it.toRecord() }, { it.toModel() })

    private fun characters(model: List<VnCharacter>) = roundTrip(model, ListSerializer(VnCharacterRecord.serializer()), { list -> list.map { it.toRecord() } }, { list -> list.map { it.toModel() } })

    private fun releases(model: List<VnRelease>) = roundTrip(model, ListSerializer(VnReleaseRecord.serializer()), { list -> list.map { it.toRecord() } }, { list -> list.map { it.toModel() } })

    @Test
    fun aFilledDetailsModelRoundTrips() {
        assertEquals(fullDetails(), details(fullDetails()))
    }

    @Test
    fun aDetailsModelWithEveryNullablePropertyNullRoundTrips() {
        assertEquals(nullDetails(), details(nullDetails()))
    }

    @Test
    fun aDetailsModelWithEveryListEmptyRoundTrips() {
        assertEquals(emptyDetails(), details(emptyDetails()))
    }

    @Test
    fun aFilledCharacterRoundTrips() {
        assertEquals(listOf(fullCharacter(), fullCharacter().copy(id = "c2")), characters(listOf(fullCharacter(), fullCharacter().copy(id = "c2"))))
    }

    @Test
    fun aCharacterWithEveryNullablePropertyNullRoundTrips() {
        assertEquals(listOf(nullCharacter()), characters(listOf(nullCharacter())))
    }

    @Test
    fun anEmptyListOfCharactersRoundTrips() {
        assertEquals(emptyList<VnCharacter>(), characters(emptyList()))
    }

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
    fun everyStateOfReleasedRoundTripsInEveryModelThatHoldsOne() {
        for (released in RELEASED_STATES) {
            val details = fullDetails(released)
            assertEquals("summary $released", details, details(details))
            assertEquals("relation $released", released, details(details).relations.single().released)
            assertEquals("release $released", listOf(fullRelease(released)), releases(listOf(fullRelease(released))))
        }
    }

    @Test
    fun aRecordHoldsTheNumberOfTheVnAndTheCanonicalTextOfTheDate() {
        val record =
            fullDetails(
                org.vndba.support.vndbmodel.Released
                    .YearOnly(999),
            ).toRecord()

        assertEquals(4, record.summary.id)
        assertEquals("0999", record.summary.released)
        assertEquals(7, record.relations.single().id)
    }

    @Test
    fun theTextOfARecordHoldsEveryKeyEvenWhenNull() {
        val text = Json.encodeToString(VnDetailsRecord.serializer(), nullDetails().toRecord())

        assertTrue("explicit nulls are kept: $text", text.contains("\"alttitle\":null"))
    }

    @Test
    fun aRecordWithAnInvalidVnNumberIsRejectedWhenItBecomesAModel() {
        val record = fullDetails().toRecord()
        val broken = record.copy(summary = record.summary.copy(id = 0))

        val failure = runCatching { broken.toModel() }.exceptionOrNull()

        assertTrue("expected IllegalArgumentException, got $failure", failure is IllegalArgumentException)
        assertEquals(VnId(4), record.toModel().summary.id)
    }
}
