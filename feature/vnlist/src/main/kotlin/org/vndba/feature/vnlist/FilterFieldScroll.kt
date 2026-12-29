package org.vndba.feature.vnlist

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import kotlin.math.roundToInt

/**
 * Moves the filter field with the list: UI state only (`ARCH-STATE-2`). The field moves by the distance of the list, in
 * both directions, and this connection consumes nothing. [topItemScroll] gives the distance scrolled in the first item,
 * or null when that item is out of the screen: at the top of the list the field is always shown.
 */
@Stable
internal class FilterFieldScroll(
    private val topItemScroll: () -> Int?,
) : NestedScrollConnection {
    /** The distance that takes the field out of the screen. 0 before the first layout. */
    var travelPx: Int by mutableIntStateOf(0)

    /** Where the scrolls have left the field, between `-travelPx` and 0. */
    private var shiftPx by mutableFloatStateOf(0f)

    /** Not rounded: the shift is taken from it at each step of a scroll, and the roundings would add up. */
    private val exactOffsetPx: Float
        get() {
            val lowest = maxOf(-travelPx.toFloat(), -(topItemScroll() ?: Int.MAX_VALUE).toFloat())
            return shiftPx.coerceIn(lowest, 0f)
        }

    /** The position of the field: 0 when it is shown, `-travelPx` when it is out. Read it in the layout phase. */
    val offsetPx: Int get() = exactOffsetPx.roundToInt()

    fun show() {
        shiftPx = 0f
    }

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        shiftPx = exactOffsetPx
        return Offset.Zero
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        shiftPx = (shiftPx + consumed.y).coerceIn(-travelPx.toFloat(), 0f)
        return Offset.Zero
    }
}
