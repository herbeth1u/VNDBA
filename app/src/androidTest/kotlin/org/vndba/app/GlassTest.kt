package org.vndba.app

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.vndba.core.ui.glass.GlassLens
import org.vndba.core.ui.glass.glass
import org.vndba.core.ui.glass.glassSource
import org.vndba.core.ui.glass.rememberGlassBackdrop
import org.vndba.core.uitesting.LaunchEffectsRule
import org.vndba.core.uitesting.MinSdkTest
import org.vndba.core.uitesting.waitForDisplayed

private const val GLASS_TAG = "glass"

/** The glass on a real Android runtime: the JVM draws nothing. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class GlassTest {
    /** The orders are those of [VnListFlowTest]. */
    @get:Rule(order = 0)
    internal val session = SessionTestRule()

    @get:Rule(order = 1)
    internal val preferences = PreferencesTestRule()

    @get:Rule(order = 2)
    internal val consent = ConsentTestRule()

    @get:Rule(order = 2)
    internal val listCriteria = ListCriteriaTestRule()

    @get:Rule(order = 3)
    val launchEffects = LaunchEffectsRule(MainActivity::class.java)

    @get:Rule(order = 4)
    val compose = createAndroidComposeRule<MainActivity>(ComposeUiTestConfig(effectContext = launchEffects.effectContext))

    @MinSdkTest
    @Test
    fun theGlassFollowsTheScroll() {
        val listState = LazyListState()
        compose.runOnUiThread { showGlassOverAList(listState) }
        compose.waitForDisplayed(hasTestTag(GLASS_TAG))

        val first = centreOfTheGlass()
        assertTrue("Over the red item: $first", first.red > first.green)

        compose.runOnUiThread { runBlocking { listState.scrollToItem(1) } }

        val second = centreOfTheGlass()
        assertTrue("Over the green item: $second", second.green > second.red)
    }

    private fun showGlassOverAList(listState: LazyListState) {
        compose.activity.setContent {
            val backdrop =
                rememberGlassBackdrop { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            Box(contentAlignment = Alignment.Center) {
                LazyColumn(modifier = Modifier.fillMaxSize().glassSource(backdrop), state = listState) {
                    itemsIndexed(listOf(Color.Red, Color.Green), key = { index, _ -> index }) { _, color ->
                        Spacer(Modifier.fillParentMaxSize().background(color))
                    }
                }
                Box(
                    modifier =
                        Modifier
                            .testTag(GLASS_TAG)
                            .size(width = 200.dp, height = 56.dp)
                            .glass(
                                backdrop = backdrop,
                                tint = Color.White.copy(alpha = 0.5f),
                                rim = Color.White,
                                lens = GlassLens(radius = 28.dp, band = 16.dp, power = 24.dp),
                            ),
                )
            }
        }
    }

    private fun centreOfTheGlass(): Color {
        compose.waitForIdle()
        val pixels = compose.onNode(hasTestTag(GLASS_TAG)).captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height / 2]
    }
}
