package org.vndba.data.vndetails.database

import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** `L3-I13`: the codec of the bytes and the hash of the layout of the records. */
class VnDetailsBlobCodecTest {
    @Serializable
    private data class Base(
        val id: Int,
        val name: String,
    )

    @Serializable
    private data class Added(
        val id: Int,
        val name: String,
        val extra: String?,
    )

    @Serializable
    private data class Renamed(
        val id: Int,
        val title: String,
    )

    @Serializable
    private data class Retyped(
        val id: Long,
        val name: String,
    )

    @Serializable
    private data class MadeNullable(
        val id: Int,
        val name: String?,
    )

    @Serializable
    private data class Nested(
        val inner: List<Base>,
    )

    @Serializable
    private data class NestedAdded(
        val inner: List<Added>,
    )

    @Test
    fun decodeIsTheInverseOfEncode() {
        for (text in listOf("", "[]", "plain ASCII", "日本語のテキスト", "emoji 😀 and \"quotes\"\nnewline")) {
            assertEquals(text, VnDetailsBlobCodec.decode(VnDetailsBlobCodec.encode(text)))
        }
    }

    @Test
    fun encodeCompressesRepetitiveText() {
        val text = "abcdefgh".repeat(10_000)

        assertTrue(VnDetailsBlobCodec.encode(text).size < text.length / 10)
    }

    @Test
    fun decodeRejectsBytesThatAreNotGzip() {
        val failure = runCatching { VnDetailsBlobCodec.decode(byteArrayOf(1, 2, 3, 4)) }.exceptionOrNull()

        assertTrue("expected IOException, got $failure", failure is IOException)
    }

    @Test
    fun decodeRejectsATruncatedGzipStream() {
        val encoded = VnDetailsBlobCodec.encode("some text that is long enough to need more than a few bytes. ".repeat(50))

        val failure = runCatching { VnDetailsBlobCodec.decode(encoded.copyOf(encoded.size / 2)) }.exceptionOrNull()

        assertTrue("expected IOException, got $failure", failure is IOException)
    }

    @Test
    fun theLayoutHashHasSixteenLowerCaseHexadecimalCharactersAndIsStable() {
        for (section in DetailsSection.entries) {
            val hash = VnDetailsBlobCodec.layoutHash(section)

            assertEquals(LAYOUT_HASH_LENGTH, hash.length)
            assertTrue("not lower case hexadecimal: $hash", hash.all { it in '0'..'9' || it in 'a'..'f' })
            assertEquals(hash, VnDetailsBlobCodec.layoutHash(section))
        }
    }

    @Test
    fun theThreeSectionsHaveThreeHashes() {
        val hashes = DetailsSection.entries.map { VnDetailsBlobCodec.layoutHash(it) }

        assertEquals(3, hashes.toSet().size)
    }

    @Test
    fun theHashChangesWhenAPropertyIsAddedRenamedOrRetyped() {
        val base = VnDetailsBlobCodec.layoutHash(Base.serializer().descriptor)

        assertEquals(base, VnDetailsBlobCodec.layoutHash(Base.serializer().descriptor))
        assertNotEquals("added", base, VnDetailsBlobCodec.layoutHash(Added.serializer().descriptor))
        assertNotEquals("renamed", base, VnDetailsBlobCodec.layoutHash(Renamed.serializer().descriptor))
        assertNotEquals("retyped", base, VnDetailsBlobCodec.layoutHash(Retyped.serializer().descriptor))
        assertNotEquals("made nullable", base, VnDetailsBlobCodec.layoutHash(MadeNullable.serializer().descriptor))
    }

    @Test
    fun theHashChangesWhenANestedRecordChanges() {
        assertNotEquals(
            VnDetailsBlobCodec.layoutHash(Nested.serializer().descriptor),
            VnDetailsBlobCodec.layoutHash(NestedAdded.serializer().descriptor),
        )
    }

    @Test
    fun describeListsTheNamesAndTheTypesOfTheProperties() {
        val text = VnDetailsBlobCodec.describe(MadeNullable.serializer().descriptor)

        assertTrue(text, text.endsWith("(id:kotlin.Int(),name:kotlin.String?())"))
    }
}
