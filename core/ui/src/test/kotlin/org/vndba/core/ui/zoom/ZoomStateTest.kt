package org.vndba.core.ui.zoom

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

/** The computations are in `Float`: a hundredth of a pixel is not a difference. */
private const val DELTA = 0.01f

class ZoomStateTest {
    private val container = Size(1000f, 2000f)
    private val center = Offset(500f, 1000f)

    private fun zoomState(
        aspectRatio: Float,
        scale: Float = 1f,
    ) = ZoomState().apply {
        this.aspectRatio = aspectRatio
        onContainerChanged(container)
        transform(center, Offset.Zero, scale)
    }

    /** [content] is the size of the image at the scale 1. */
    private fun assertInBounds(
        state: ZoomState,
        content: Size,
        container: Size,
    ) {
        val boundX = max(0f, (content.width * state.scale - container.width) / 2f)
        val boundY = max(0f, (content.height * state.scale - container.height) / 2f)
        val case = "scale ${state.scale}, offset ${state.offset}"
        assertTrue(case, abs(state.offset.x) <= boundX + DELTA)
        assertTrue(case, abs(state.offset.y) <= boundY + DELTA)
    }

    @Test
    fun theImageStaysInItsBounds() {
        val contents = mapOf(2f / 3f to Size(1000f, 1500f), 16f / 9f to Size(1000f, 562.5f))
        for ((aspectRatio, content) in contents) {
            val random = Random(8)
            val state = zoomState(aspectRatio)
            var centredOnOneAxis = 0
            repeat(1_000) {
                state.transform(
                    centroid = Offset(random.nextFloat() * container.width, random.nextFloat() * container.height),
                    pan = Offset(random.nextFloat() * 1_000f - 500f, random.nextFloat() * 1_000f - 500f),
                    zoom = 0.5f + random.nextFloat() * 1.5f,
                )

                assertTrue("${state.scale}", state.scale in 1f..5f)
                assertInBounds(state, content, container)
                if (state.isZoomed && content.height * state.scale < container.height) {
                    centredOnOneAxis++
                    assertEquals(0f, state.offset.y, 0f)
                }
            }
            assertTrue("The case of a smaller axis did not happen", centredOnOneAxis > 0)
        }
    }

    @Test
    fun thePointUnderTheFingersStays() {
        val state = zoomState(aspectRatio = 0.5f)
        val centroid = Offset(700f, 600f)

        fun pointUnderTheFingers() = (centroid - center - state.offset) / state.scale
        val before = pointUnderTheFingers()

        state.transform(centroid, Offset.Zero, zoom = 2f)

        assertEquals(2f, state.scale, 0f)
        assertEquals(Offset(-200f, 400f), state.offset)
        assertEquals(before, pointUnderTheFingers())
    }

    @Test
    fun theDoubleTapHasThreeSteps() {
        val steps = mapOf(1f to 2.5f, 2.5f to 5f, 5f to 1f, 1.7f to 2.5f, 2.495f to 5f, 4.995f to 1f)
        for ((scale, next) in steps) {
            assertEquals("From $scale", next, zoomState(aspectRatio = 0.5f, scale = scale).nextScale(), 0f)
        }
    }

    @Test
    fun aNewContainerBringsTheImageBack() {
        val state = zoomState(aspectRatio = 0.5f, scale = 5f)
        state.transform(center, Offset(10_000f, 10_000f), zoom = 1f)
        assertEquals(Offset(2_000f, 4_000f), state.offset)

        val rotated = Size(2000f, 1000f)
        state.onContainerChanged(rotated)

        assertEquals(5f, state.scale, 0f)
        assertInBounds(state, content = Size(500f, 1000f), container = rotated)
        assertEquals(Offset(250f, 2_000f), state.offset)
        assertFalse(zoomState(aspectRatio = 0.5f).isZoomed)
    }
}
