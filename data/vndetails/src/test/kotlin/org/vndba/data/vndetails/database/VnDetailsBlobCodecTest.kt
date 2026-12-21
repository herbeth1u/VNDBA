package org.vndba.data.vndetails.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * `L3-I13`: what this module decides about the stored bytes. The compression and the hash are tested where they live,
 * in `GzipTextTest` and `SerialLayoutTest` of `:core:common`.
 */
class VnDetailsBlobCodecTest {
    @Test
    fun decodeIsTheInverseOfEncode() {
        for (text in listOf("", "[]", "日本語のテキスト", "emoji 😀 and \"quotes\"\nnewline")) {
            assertEquals(text, VnDetailsBlobCodec.decode(VnDetailsBlobCodec.encode(text)))
        }
    }

    @Test
    fun decodeRejectsBytesThatAreNotGzip() {
        val failure = runCatching { VnDetailsBlobCodec.decode(byteArrayOf(1, 2, 3, 4)) }.exceptionOrNull()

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
}
