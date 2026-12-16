package org.vndba.domain.designsystem.scroller

import androidx.compose.foundation.lazy.LazyListState
import kotlin.math.roundToInt

/**
 * What a lazy list reports about where it is: the index of the first visible item, how many pixels of it have scrolled
 * out of view, its height in pixels, and the number of items of the list.
 */
internal data class ListPosition(
    val firstIndex: Int,
    val firstOffset: Int,
    val firstSize: Int,
    val totalCount: Int,
)

/**
 * The mapping between the position of a list and a value from 0 to 1, in both directions. It is plain arithmetic on
 * the numbers that a lazy list reports, so that it can be tested on the JVM.
 *
 * Hypothesis H1 of lot L1: the value is the index of the first visible item plus the part of that item that has
 * scrolled out of view, divided by the number of items minus one. It does not depend on the heights of the items that
 * are not on screen, so it never moves backwards while the list scrolls forward, whatever the heights are. The two
 * ends are exact: the value is 0 when the list cannot scroll backwards and 1 when it cannot scroll forwards.
 */
internal object ScrollPosition {
    /**
     * The value for a list at [position]. [atStart] and [atEnd] tell that the list cannot scroll backwards and
     * forwards.
     */
    fun fraction(
        position: ListPosition,
        atStart: Boolean,
        atEnd: Boolean,
    ): Float =
        when {
            position.totalCount <= 1 || atStart -> {
                0f
            }

            atEnd -> {
                1f
            }

            else -> {
                val scrolledPart =
                    if (position.firstSize > 0) {
                        (position.firstOffset.toFloat() / position.firstSize).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                ((position.firstIndex + scrolledPart) / (position.totalCount - 1)).coerceIn(0f, 1f)
            }
        }

    /** The index of the item that a [fraction] from 0 to 1 designates in a list of [totalCount] items. */
    fun indexAt(
        fraction: Float,
        totalCount: Int,
    ): Int =
        if (totalCount <= 1) {
            0
        } else {
            (fraction.coerceIn(0f, 1f) * (totalCount - 1)).roundToInt().coerceIn(0, totalCount - 1)
        }
}

/** The position of the list from 0 (at the start) to 1 (at the end), as [ScrollPosition] defines it. */
internal fun LazyListState.scrollFraction(): Float {
    val info = layoutInfo
    val first = info.visibleItemsInfo.firstOrNull() ?: return 0f
    return ScrollPosition.fraction(
        position =
            ListPosition(
                firstIndex = firstVisibleItemIndex,
                firstOffset = firstVisibleItemScrollOffset,
                firstSize = first.size,
                totalCount = info.totalItemsCount,
            ),
        atStart = !canScrollBackward,
        atEnd = !canScrollForward,
    )
}
