package org.vndba.feature.vnlist

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterFieldScrollTest {
    /** Null: the first item is out of the screen. */
    private var topItemScroll: Int? = null

    private val field = FilterFieldScroll { topItemScroll }.apply { travelPx = 200 }

    /** One step of a scroll in which the list moves by [consumed]. The field consumes nothing of it. */
    private fun scroll(consumed: Float) {
        val delta = Offset(x = 0f, y = consumed)
        assertEquals(Offset.Zero, field.onPreScroll(delta, NestedScrollSource.UserInput))
        assertEquals(Offset.Zero, field.onPostScroll(consumed = delta, available = Offset.Zero, NestedScrollSource.UserInput))
    }

    @Test
    fun theFieldFollowsTheList() {
        assertEquals(0, field.offsetPx)
        for ((consumed, expected) in listOf(-50f to -50, -500f to -200, 30f to -170, 500f to 0)) {
            scroll(consumed)
            assertEquals("after $consumed", expected, field.offsetPx)
        }

        // The parts of a pixel are not lost from one step to the next.
        repeat(10) { scroll(-0.4f) }
        assertEquals(-4, field.offsetPx)
    }

    @Test
    fun theTopOfTheListShowsTheField() {
        scroll(-500f)
        for ((scrolled, expected) in listOf(300 to -200, 40 to -40, 0 to 0)) {
            topItemScroll = scrolled
            assertEquals("$scrolled px in the first item", expected, field.offsetPx)
        }

        // The next scroll starts from the position that is shown, not from -200.
        field.onPreScroll(Offset(x = 0f, y = -10f), NestedScrollSource.UserInput)
        topItemScroll = 10
        field.onPostScroll(consumed = Offset(x = 0f, y = -10f), available = Offset.Zero, NestedScrollSource.UserInput)
        assertEquals(-10, field.offsetPx)
        topItemScroll = null
        assertEquals(-10, field.offsetPx)
    }

    @Test
    fun showBringsTheFieldBack() {
        scroll(-500f)
        field.show()
        assertEquals(0, field.offsetPx)

        field.travelPx = 0
        scroll(-50f)
        assertEquals("before the first layout", 0, field.offsetPx)
    }
}
