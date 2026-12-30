package org.vndba.core.ui.header

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource

/**
 * A header that folds before its content scrolls, and unfolds once the content is at its top: UI state only
 * (`ARCH-STATE-2`). All distances are in pixels.
 */
@Stable
class CollapsingHeaderState internal constructor(
    initialFoldedPx: Float,
) : NestedScrollConnection {
    private var range by mutableFloatStateOf(0f)

    /** 0 when the header is expanded, [rangePx] when it is collapsed. */
    var foldedPx: Float by mutableFloatStateOf(initialFoldedPx)
        private set

    /** The distance between the expanded and the collapsed header. Setting it holds [foldedPx] inside `0..rangePx`. */
    var rangePx: Float
        get() = range
        set(value) {
            range = value.coerceAtLeast(0f)
            // Not observed: a composition that sets the range must not run again at each step of the folding.
            val folded = Snapshot.withoutReadObservation { foldedPx }
            foldedPx = folded.coerceIn(0f, value.coerceAtLeast(0f))
        }

    /** The same, from 0 to 1. 0 when [rangePx] is 0. */
    val foldedFraction: Float
        get() = if (range > 0f) (foldedPx / range).coerceIn(0f, 1f) else 0f

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset = if (available.y < 0f) moveBy(available.y) else Offset.Zero

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = if (available.y > 0f) moveBy(available.y) else Offset.Zero

    /** Folds for a negative [delta] and unfolds for a positive one. Returns the part that was used. */
    private fun moveBy(delta: Float): Offset {
        val before = foldedPx.coerceIn(0f, range)
        val after = (before - delta).coerceIn(0f, range)
        if (after == before) return Offset.Zero
        foldedPx = after
        return Offset(x = 0f, y = before - after)
    }

    internal companion object {
        val Saver: Saver<CollapsingHeaderState, Float> =
            Saver(save = { it.foldedPx }, restore = { CollapsingHeaderState(it) })
    }
}

/** The position survives a recreated Activity and a change of destination. */
@Composable
fun rememberCollapsingHeaderState(): CollapsingHeaderState =
    rememberSaveable(saver = CollapsingHeaderState.Saver) { CollapsingHeaderState(initialFoldedPx = 0f) }
