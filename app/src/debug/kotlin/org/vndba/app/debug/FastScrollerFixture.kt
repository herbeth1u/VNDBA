package org.vndba.app.debug

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.vndba.domain.designsystem.scroller.FastScroller
import org.vndba.domain.designsystem.scroller.scrollFraction
import org.vndba.domain.designsystem.theme.VndbaTheme
import kotlin.random.Random

/**
 * Debug only, never in the release APK (declared in `app/src/debug`). It hosts the fast scroller of lot L1 on a list
 * of 3,000 items of very different heights (48 to 319 dp) so that hypotheses H1 to H3 can be measured on the emulator.
 * It logs under the tag [TAG]:
 * - `TRACK`: the bounds of the track in the window, in pixels, so that a script can aim at the thumb.
 * - `H1`: once a second while the list moves, the largest distance in percent of the track that the thumb moved against
 *   the direction of the list since the start, and the number of frames in which the list moved.
 * - `H3`: the cost of one label lookup, in nanoseconds, per run (one warm-up run, then five).
 */
class FastScrollerFixtureActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { VndbaTheme { FastScrollerFixture() } }
    }
}

private const val TAG = "FsFixture"
private const val COUNT = 3_000

@Composable
private fun FastScrollerFixture() {
    val heights = remember { List(COUNT) { (48 + Random(it).nextInt(0, 272)).dp } }
    val labels = remember { List(COUNT) { ('A' + it * 26 / COUNT).toString() }.toImmutableList() }
    val state = rememberLazyListState()
    LaunchedEffect(Unit) { withContext(Dispatchers.Default) { measureLookups(labels) } }
    LaunchedEffect(state) { recordThumbMoves(state) }
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .onGloballyPositioned {
                    val b = it.boundsInWindow()
                    Log.i(TAG, "TRACK ${b.left.toInt()} ${b.top.toInt()} ${b.right.toInt()} ${b.bottom.toInt()}")
                },
    ) {
        LazyColumn(state = state, modifier = Modifier.fillMaxSize()) {
            items(count = COUNT, key = { it }) { index ->
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(heights[index])
                            .padding(8.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Text(text = "Item $index (${labels[index]})", modifier = Modifier.padding(16.dp))
                }
            }
        }
        FastScroller(state = state, indexLabels = labels, modifier = Modifier.align(Alignment.CenterEnd))
    }
}

/** H1: how far the thumb moved against the direction of the list, in percent of the track, at most. */
private suspend fun recordThumbMoves(state: LazyListState) {
    var previousPosition = -1L
    var previousFraction = 0f
    var worst = 0f
    var movedFrames = 0
    var lastLog = 0L
    while (true) {
        withFrameNanos { now ->
            val position = state.firstVisibleItemIndex * 1_000_000L + state.firstVisibleItemScrollOffset
            val fraction = state.scrollFraction()
            if (previousPosition >= 0 && position != previousPosition) {
                movedFrames++
                val against = if (position > previousPosition) previousFraction - fraction else fraction - previousFraction
                if (against > worst) worst = against
            }
            previousPosition = position
            previousFraction = fraction
            if (movedFrames > 0 && now - lastLog > 1_000_000_000L) {
                lastLog = now
                Log.i(TAG, "H1 movedFrames=$movedFrames worstAgainstPct=${"%.4f".format(worst * 100)}")
            }
        }
    }
}

/** H3: the cost of `labels.getOrNull(index)` as the scroller calls it, with indices in a random order. */
private fun measureLookups(labels: ImmutableList<String>) {
    val indices = IntArray(COUNT) { Random(it).nextInt(COUNT) }
    var sink = 0
    for (run in 0..5) {
        val ns = LongArray(COUNT)
        for (i in 0 until COUNT) {
            val t0 = System.nanoTime()
            val label = labels.getOrNull(indices[i])
            ns[i] = System.nanoTime() - t0
            sink += label?.length ?: 0
        }
        ns.sort()
        val name = if (run == 0) "warmup" else "run$run"
        Log.i(TAG, "H3 $name lookups=$COUNT medianNs=${ns[COUNT / 2]} p95Ns=${ns[COUNT * 95 / 100]} maxNs=${ns[COUNT - 1]} sink=$sink")
    }
}
