package org.vndba.core.ui.scroller

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import kotlin.math.roundToInt

/**
 * What a lazy list reports about where it is: the index of the first visible item, how many pixels of it have scrolled
 * out of view, its height in pixels, and the number of items of the list. In a grid, [itemsInRow] is the number of
 * items in the row of the first one, and the height is that of the row.
 */
internal data class ListPosition(
    val firstIndex: Int,
    val firstOffset: Int,
    val firstSize: Int,
    val totalCount: Int,
    val itemsInRow: Int = 1,
)

/**
 * The mapping between the position of a list and a value from 0 to 1, in both directions. It is plain arithmetic on
 * the numbers that a lazy list reports, so that it can be tested on the JVM.
 *
 * Hypothesis H1 of lot L1: the value is the index of the first visible item plus the part of that item that has
 * scrolled out of view, divided by the number of items minus one. It does not depend on the heights of the items that
 * are not on screen, so it never moves backwards while the list scrolls forward, whatever the heights are. The two
 * ends are exact: the value is 0 when the list cannot scroll backwards and 1 when it cannot scroll forwards.
 *
 * In a grid, a whole row scrolls out of view at once, so the part counts for all the items of the row.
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
                ((position.firstIndex + scrolledPart * position.itemsInRow) / (position.totalCount - 1)).coerceIn(
                    0f,
                    1f,
                )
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

/** The same position for a grid whose rows scroll vertically. */
internal fun LazyGridState.scrollFraction(): Float {
    val info = layoutInfo
    val first = info.visibleItemsInfo.firstOrNull() ?: return 0f
    val row = info.visibleItemsInfo.filter { it.row == first.row }
    return ScrollPosition.fraction(
        position =
            ListPosition(
                firstIndex = firstVisibleItemIndex,
                firstOffset = firstVisibleItemScrollOffset,
                firstSize = row.maxOf { it.size.height },
                totalCount = info.totalItemsCount,
                itemsInRow = row.size,
            ),
        atStart = !canScrollBackward,
        atEnd = !canScrollForward,
    )
}

/** The same position for a staggered grid, from its visible item with the lowest index. */
internal fun LazyStaggeredGridState.scrollFraction(): Float {
    val info = layoutInfo
    val first = info.visibleItemsInfo.minByOrNull { it.index } ?: return 0f
    return ScrollPosition.fraction(
        position =
            ListPosition(
                firstIndex = first.index,
                firstOffset = (-first.offset.y).coerceAtLeast(0),
                firstSize = first.size.height,
                totalCount = info.totalItemsCount,
            ),
        atStart = !canScrollBackward,
        atEnd = !canScrollForward,
    )
}
