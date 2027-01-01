package org.vndba.data.vndetails.database

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.data.vndetails.model.CharacterVns
import org.vndba.data.vndetails.model.VnDetails
import org.vndba.support.vndbmodel.VnId

/**
 * `L3-I13`: model, record and JSON text lose nothing. The records are encoded and decoded as JSON text between the two
 * conversions, as the DataSource does. The records are covered by a filled model, a model whose nullable
 * properties are all null, and a model whose lists are all empty.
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
    fun theLinkedVisualNovelsComeBackUnchanged() {
        for (vns in listOf(fullCharacterVns(), nullCharacterVns(), CharacterVns(emptyList(), emptyList()))) {
            assertEquals(vns, roundTrip(vns, CharacterVnsRecord.serializer(), { it.toRecord() }, { it.toModel() }))
            val list = vns.visualNovels
            assertEquals(list, roundTrip(list, ListSerializer(LinkedVnRecord.serializer()), { l -> l.map { it.toRecord() } }, { l -> l.map { it.toModel() } }))
        }
    }

    @Test
    fun everyStateOfReleasedRoundTripsInEveryModelThatHoldsOne() {
        for (released in RELEASED_STATES) {
            val details = fullDetails(released)
            assertEquals("summary $released", details, details(details))
            assertEquals("relation $released", released, details(details).relations.single().released)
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
