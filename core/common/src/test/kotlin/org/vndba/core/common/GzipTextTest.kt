package org.vndba.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class GzipTextTest {
    @Test
    fun gunzipIsTheInverseOfGzip() {
        for (text in listOf("", "[]", "plain ASCII", "日本語のテキスト", "emoji 😀 and \"quotes\"\nnewline")) {
            assertEquals(text, gunzipText(gzipText(text)))
        }
    }

    @Test
    fun gzipCompressesRepetitiveText() {
        val text = "abcdefgh".repeat(10_000)

        assertTrue(gzipText(text).size < text.length / 10)
    }

    @Test
    fun gunzipRejectsBytesThatAreNotGzip() {
        val failure = runCatching { gunzipText(byteArrayOf(1, 2, 3, 4)) }.exceptionOrNull()

        assertTrue("expected IOException, got $failure", failure is IOException)
    }

    @Test
    fun gunzipRejectsATruncatedStream() {
        val bytes = gzipText("some text that is long enough to need more than a few bytes. ".repeat(50))

        val failure = runCatching { gunzipText(bytes.copyOf(bytes.size / 2)) }.exceptionOrNull()

        assertTrue("expected IOException, got $failure", failure is IOException)
    }
}
