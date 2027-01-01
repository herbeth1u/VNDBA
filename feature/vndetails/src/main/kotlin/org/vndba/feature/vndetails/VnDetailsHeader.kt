package org.vndba.feature.vndetails

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import org.vndba.core.media.NetworkImage
import org.vndba.core.ui.glass.GlassBackdrop
import org.vndba.core.ui.header.CollapsingHeaderState
import org.vndba.core.ui.header.rememberCollapsingHeaderState
import org.vndba.domain.designsystem.components.GlassCounter
import org.vndba.domain.designsystem.gallery.GalleryImageUi
import org.vndba.domain.designsystem.glass.GlassStyle
import org.vndba.domain.designsystem.glass.glassSurface
import org.vndba.domain.designsystem.loading.ShimmerBox
import org.vndba.domain.designsystem.message.asString
import kotlin.math.roundToInt
import org.vndba.domain.designsystem.R as DesignSystemR

/** The expanded header: at most this height, and this part of the height of the pane. */
private val HEADER_MAX_HEIGHT = 368.dp
private const val HEADER_FRACTION = 0.45f

/** Under the status bar: 8 + the back button 40 + 4 + the capsule 48 + 4. */
private val COLLAPSED_HEADER_HEIGHT = 104.dp

internal val CAPSULE_HEIGHT = 48.dp
private val CAPSULE_GAP = 4.dp
private val COVER_FADE_HEIGHT = 32.dp

/** The space between the counter and the capsule, and between the counter and the end of the pane. */
private val CounterGap = 12.dp

private val CapsuleShape = RoundedCornerShape(24.dp)

/** The place of the header in the pane. Its values change with the scroll: they are read in the layout phase. */
@Stable
internal class HeaderPlace(
    val state: CollapsingHeaderState,
    val expanded: Dp,
    val collapsed: Dp,
    private val expandedPx: Float,
) {
    /** The distance between the top of the pane and the bottom of the header. */
    val bottomPx: Float
        get() = expandedPx - state.foldedPx
}

@Composable
internal fun rememberHeaderPlace(
    paneHeight: Dp,
    statusBarHeight: Dp,
): HeaderPlace {
    val state = rememberCollapsingHeaderState()
    val density = LocalDensity.current
    val collapsed = statusBarHeight + COLLAPSED_HEADER_HEIGHT
    val expanded = maxOf(minOf(HEADER_MAX_HEIGHT, paneHeight * HEADER_FRACTION), collapsed)
    return remember(state, density, expanded, collapsed) {
        with(density) {
            state.rangePx = (expanded - collapsed).toPx()
            HeaderPlace(state, expanded, collapsed, expandedPx = expanded.toPx())
        }
    }
}

/** At [distance] above the bottom of the header, and moving with it. */
internal fun Modifier.aboveHeaderBottom(
    place: HeaderPlace,
    distance: Dp,
): Modifier = offset { IntOffset(x = 0, y = (place.bottomPx - distance.toPx()).roundToInt()) }

/** The images and the fade under them. It is a part of the source of the glass. */
@Suppress("LongParameterList") // The images, and the place of the header.
@Composable
internal fun Cover(
    images: ImmutableList<GalleryImageUi>,
    isLoading: Boolean,
    pagerState: PagerState,
    place: HeaderPlace,
    onOpenImage: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    // Collapsed, the cover ends in the middle of the capsule.
                    val overlap = (CAPSULE_HEIGHT / 2).toPx() * place.state.foldedFraction
                    val height = (place.bottomPx - overlap).roundToInt().coerceAtLeast(0)
                    val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                    layout(placeable.width, height) { placeable.place(0, 0) }
                }.clipToBounds(),
    ) {
        Box(
            modifier =
                Modifier
                    .wrapContentHeight(align = Alignment.Top, unbounded = true)
                    .fillMaxWidth()
                    .height(place.expanded)
                    .offset { IntOffset(x = 0, y = -(place.state.foldedPx / 2f).roundToInt()) }
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            if (isLoading) ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RectangleShape)
            if (images.isNotEmpty()) Carousel(images, pagerState, onOpenImage)
        }
        CoverFade(Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun Carousel(
    images: ImmutableList<GalleryImageUi>,
    pagerState: PagerState,
    onOpenImage: (Int) -> Unit,
) {
    val openLabel = stringResource(R.string.vndetails_open_image)
    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
        images.getOrNull(page)?.let { image ->
            NetworkImage(
                url = image.url,
                isBlurred = image.isHidden,
                modifier = Modifier.fillMaxSize().clickable(onClickLabel = openLabel) { onOpenImage(page) },
                contentDescription = image.description.asString(),
            )
        }
    }
}

/** From the image to the background of the page. */
@Composable
private fun CoverFade(modifier: Modifier = Modifier) {
    val surface = MaterialTheme.colorScheme.surface
    val brush =
        remember(surface) {
            Brush.verticalGradient(
                0f to surface.copy(alpha = 0f),
                0.25f to surface.copy(alpha = 0.16f),
                0.5f to surface.copy(alpha = 0.5f),
                0.75f to surface.copy(alpha = 0.84f),
                1f to surface,
            )
        }
    Spacer(modifier = modifier.fillMaxWidth().height(COVER_FADE_HEIGHT).background(brush))
}

/** The tabs, in glass. A tap calls [onSelectTab] with the position of the tab. */
@Composable
internal fun TabsCapsule(
    selectedTab: Int,
    backdrop: GlassBackdrop,
    place: HeaderPlace,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier =
            Modifier
                .aboveHeaderBottom(place, CAPSULE_HEIGHT + CAPSULE_GAP)
                .padding(horizontal = 8.dp)
                .fillMaxWidth()
                .height(CAPSULE_HEIGHT)
                .glassSurface(backdrop, GlassStyle.Capsule, scheme.surface)
                .clip(CapsuleShape)
                .then(modifier)
                .padding(horizontal = 8.dp),
    ) {
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            edgePadding = 0.dp,
            divider = {},
            minTabWidth = 0.dp,
        ) {
            VnDetailsTab.entries.forEachIndexed { index, tab ->
                Tab(
                    selected = index == selectedTab,
                    onClick = { onSelectTab(index) },
                    // With a large font, a tab would be higher than the capsule, which would cut the indicator.
                    modifier = Modifier.height(CAPSULE_HEIGHT),
                    text = { Text(text = stringResource(tab.titleId()), softWrap = false, maxLines = 1) },
                    selectedContentColor = scheme.primary,
                    unselectedContentColor = scheme.onSurface,
                )
            }
        }
    }
}

private fun VnDetailsTab.titleId(): Int =
    when (this) {
        VnDetailsTab.Summary -> R.string.vndetails_tab_summary
        VnDetailsTab.Tags -> R.string.vndetails_tab_tags
        VnDetailsTab.Relations -> R.string.vndetails_tab_relations
        VnDetailsTab.Characters -> R.string.vndetails_tab_characters
        VnDetailsTab.Releases -> R.string.vndetails_tab_releases
        VnDetailsTab.Staff -> R.string.vndetails_tab_staff
    }

/** "2 / 11" over the end of the capsule. It fades while the header folds. */
@Composable
internal fun BoxScope.CoverCounter(
    page: Int,
    count: Int,
    backdrop: GlassBackdrop,
    place: HeaderPlace,
) {
    GlassCounter(
        text = stringResource(DesignSystemR.string.ds_counter, "${page + 1}", "$count"),
        contentDescription = stringResource(DesignSystemR.string.ds_counter_description, "${page + 1}", "$count"),
        backdrop = backdrop,
        modifier =
            Modifier
                .align(Alignment.TopEnd)
                .padding(end = CounterGap)
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val bottom = place.bottomPx - (CAPSULE_HEIGHT + CAPSULE_GAP + CounterGap).toPx()
                    layout(placeable.width, placeable.height) {
                        placeable.place(x = 0, y = bottom.roundToInt() - placeable.height)
                    }
                }.graphicsLayer { alpha = 1f - place.state.foldedFraction },
    )
}
