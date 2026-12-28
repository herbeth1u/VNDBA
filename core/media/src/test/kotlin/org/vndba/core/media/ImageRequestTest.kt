package org.vndba.core.media

import android.content.Context
import coil3.size.Precision
import coil3.size.Scale
import coil3.size.Size
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val URL = "https://example.org/cover.jpg"

class ImageRequestTest {
    private val context = mockk<Context>(relaxed = true)

    @Test
    fun aBlurredImageIsDecodedOnTenByFifteenPixels() =
        runTest {
            val request = imageRequest(context, URL, isBlurred = true)

            assertEquals(URL, request.data)
            assertEquals(Size(10, 15), request.sizeResolver.size())
            assertEquals(Scale.FILL, request.scale)
            assertEquals(Precision.EXACT, request.precision)
            assertEquals("$URL#blurred", request.memoryCacheKey)
        }

    @Test
    fun aSharpImageKeepsTheDefaults() {
        val request = imageRequest(context, URL, isBlurred = false)

        assertEquals(URL, request.data)
        assertNull(request.memoryCacheKey)
    }
}
