package org.vndba.core.ui.header

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import org.junit.Assert.assertEquals
import org.junit.Test

class CollapsingHeaderStateTest {
    private fun CollapsingHeaderState.preScroll(
        y: Float,
        x: Float = 0f,
    ) = onPreScroll(Offset(x, y), NestedScrollSource.UserInput)

    private fun CollapsingHeaderState.postScroll(
        y: Float,
        x: Float = 0f,
    ) = onPostScroll(Offset.Zero, Offset(x, y), NestedScrollSource.UserInput)

    @Test
    fun theHeaderFoldsBeforeTheContent() {
        val header = CollapsingHeaderState(initialFoldedPx = 0f).apply { rangePx = 200f }

        assertEquals(Offset(0f, -150f), header.preScroll(-150f, x = 30f))
        assertEquals(0.75f, header.foldedFraction, 0f)
        assertEquals(Offset(0f, -50f), header.preScroll(-100f))
        assertEquals(1f, header.foldedFraction, 0f)

        // The content moves first on the way back, then the header takes what is left.
        assertEquals(Offset.Zero, header.preScroll(50f))
        assertEquals(Offset.Zero, header.postScroll(-50f))
        assertEquals(200f, header.foldedPx, 0f)
        assertEquals(Offset(0f, 200f), header.postScroll(250f, x = 30f))
        assertEquals(0f, header.foldedPx, 0f)
    }

    @Test
    fun theRangeHoldsThePosition() {
        val header = CollapsingHeaderState(initialFoldedPx = 200f)

        header.rangePx = 200f
        assertEquals(200f, header.foldedPx, 0f)
        header.rangePx = 120f
        assertEquals(120f, header.foldedPx, 0f)

        header.rangePx = 0f
        assertEquals(0f, header.foldedPx, 0f)
        assertEquals(0f, header.foldedFraction, 0f)
        assertEquals(Offset.Zero, header.preScroll(-100f))
        assertEquals(Offset.Zero, header.postScroll(100f))
    }
}
