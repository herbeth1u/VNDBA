@file:Suppress("TooManyFunctions") // One function per layer of the page, and its previews.

package org.vndba.feature.vndetails

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.Wallpapers
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import org.vndba.core.ui.components.LoadingBar
import org.vndba.core.ui.glass.GlassBackdrop
import org.vndba.core.ui.glass.glassSource
import org.vndba.core.ui.glass.rememberGlassBackdrop
import org.vndba.core.ui.panel.rememberFloatingPanelState
import org.vndba.domain.designsystem.catalog.LanguageUi
import org.vndba.domain.designsystem.catalog.PlatformFamily
import org.vndba.domain.designsystem.catalog.PlatformUi
import org.vndba.domain.designsystem.components.RoundIconButton
import org.vndba.domain.designsystem.components.TopFade
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.message.MessageEffect
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.state.EmptyState
import org.vndba.domain.designsystem.state.ErrorState
import org.vndba.domain.designsystem.state.OfflineState
import org.vndba.domain.designsystem.state.StateAction
import org.vndba.domain.designsystem.text.FormattedTextUi
import org.vndba.domain.designsystem.text.TextPassageUi
import org.vndba.domain.designsystem.text.TextRunUi
import org.vndba.domain.designsystem.theme.VndbaTheme
import org.vndba.domain.designsystem.vote.VoteTone
import kotlin.math.roundToInt
import org.vndba.domain.designsystem.R as DesignSystemR

/** Text screens cap their content width (`UI-7`). The cap includes the padding. */
private val SummaryMaxWidth = 640.dp
private val PagePadding = 16.dp

/** The page of a visual novel, with its gallery. It has no ViewModel (`ARCH-STATE-9`). */
@Suppress("LongParameterList") // The signature is the contract of lot L8, block 8.
@Composable
fun VnDetailsScreen(
    uiState: VnDetailsUiState,
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenLink: (String) -> Unit,
    onRefresh: () -> Unit,
    onSaveImage: (url: String, target: String) -> Unit,
    onOpenSavedImage: (address: String) -> Unit,
    onShareImage: (url: String, fileName: String) -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val saveImage = rememberImageSaver(onSaveImage)
    val carousel = rememberPagerState { uiState.images.size }
    val snackbarHostState = remember { SnackbarHostState() }
    var openedImage: Int? by rememberSaveable { mutableStateOf(null) }
    // After the process was ended, the position is known before the images: it is kept until they are read.
    val galleryPage = openedImage?.takeIf { uiState.images.isNotEmpty() }

    VnDetailsPage(
        uiState = uiState,
        carousel = carousel,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onOpenLogin = onOpenLogin,
        onOpenLink = onOpenLink,
        onRefresh = onRefresh,
        onOpenImage = { openedImage = it },
        modifier = modifier,
    )
    if (galleryPage == null) {
        DetailsMessageEffect(uiState.message, snackbarHostState, onMessageShown, onOpenSavedImage)
    } else {
        VnDetailsGallery(
            images = uiState.images,
            initialPage = galleryPage,
            message = uiState.message,
            actions =
                GalleryActions(
                    onClose = { openedImage = null },
                    onSave = saveImage,
                    onShare = { onShareImage(it.url, it.fileName) },
                ),
            onPageShown = { page ->
                openedImage = page
                scope.launch { carousel.scrollToPage(page) }
            },
            onMessageShown = onMessageShown,
            onOpenSavedImage = onOpenSavedImage,
        )
    }
}

/** The page and the gallery each have a host, and the messages are the same. */
@Composable
internal fun DetailsMessageEffect(
    message: VnDetailsMessageUiState?,
    snackbarHostState: SnackbarHostState,
    onMessageShown: () -> Unit,
    onOpenSavedImage: (address: String) -> Unit,
) {
    MessageEffect(message, snackbarHostState, onMessageShown) { shown ->
        if (shown is VnDetailsMessageUiState.ImageSaved) onOpenSavedImage(shown.address)
    }
}

@Suppress("LongParameterList") // The callbacks of the contract of lot L8, block 8.
@Composable
private fun VnDetailsPage(
    uiState: VnDetailsUiState,
    carousel: PagerState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenLink: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenImage: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val panelState = rememberFloatingPanelState()
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        val top = innerPadding.calculateTopPadding()
        val bottom = innerPadding.calculateBottomPadding()
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(innerPadding).clipToBounds(),
        ) {
            val place = rememberHeaderPlace(paneHeight = maxHeight, statusBarHeight = top)
            val panelHeight = with(LocalDensity.current) { panelState.headerHeightPx.toDp() }
            // The panel is not drawn before the session and the list are read.
            val covered = bottom + if (uiState.panel == null) 0.dp else panelHeight
            val sizes = PaneSizes(maxHeight, top, covered)
            RefreshableBox(uiState, onRefresh, indicatorTop = top) {
                FoldingPage(uiState, carousel, place, sizes, onBack, onRefresh, onOpenLink, onOpenImage)
            }
            // Under the panel, and over the image: they do not move with the page.
            uiState.panel?.let { panel ->
                EntryPanel(
                    panel = panel,
                    state = panelState,
                    maxHeight = maxHeight - place.collapsed - bottom,
                    bottomInset = bottom,
                    onOpenLogin = onOpenLogin,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
            SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).padding(bottom = covered))
        }
    }
}

/** [height] is the one of the pane, and [covered] the part at its bottom that the panel and the inset cover. */
private data class PaneSizes(
    val height: Dp,
    val statusBar: Dp,
    val covered: Dp,
)

/** The tabs and the cover, then the glass over them. */
@Suppress("LongParameterList") // The parts of the page that move together.
@Composable
private fun FoldingPage(
    uiState: VnDetailsUiState,
    carousel: PagerState,
    place: HeaderPlace,
    sizes: PaneSizes,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenImage: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val tabs = rememberPagerState { VnDetailsTab.entries.size }
    val scrolls = VnDetailsTab.entries.map { rememberScrollState() }.toImmutableList()
    val backdrop = rememberPageBackdrop(place, scrolls, tabs, carousel)
    // A vertical drag on the image or on the tabs scrolls the current tab.
    val dragsTheTab = Modifier.scrollable(scrolls[tabs.currentPage], Orientation.Vertical, reverseDirection = true)
    Box(modifier = Modifier.fillMaxSize().nestedScroll(place.state)) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .glassSource(backdrop)
                    .background(MaterialTheme.colorScheme.surface),
        ) {
            HorizontalPager(
                state = tabs,
                // It starts behind the capsule: the page passes there, blurred.
                modifier =
                    Modifier
                        .aboveHeaderBottom(place, CAPSULE_HEIGHT)
                        .fillMaxWidth()
                        .height(sizes.height - place.collapsed + CAPSULE_HEIGHT),
            ) { page ->
                TabPage(VnDetailsTab.entries[page], uiState, scrolls[page], place, sizes, onRefresh, onOpenLink)
            }
            Cover(
                images = uiState.images,
                isLoading = uiState.status == VnDetailsStatus.Loading,
                pagerState = carousel,
                place = place,
                onOpenImage = onOpenImage,
                modifier = dragsTheTab,
            )
        }
        TopFade()
        if (uiState.isUpdating) LoadingBar(Modifier.aboveHeaderBottom(place, 0.dp))
        TabsCapsule(
            selectedTab = tabs.currentPage,
            backdrop = backdrop,
            place = place,
            onSelectTab = { scope.launch { tabs.animateScrollToPage(it) } },
            modifier = dragsTheTab,
        )
        if (uiState.images.isNotEmpty()) CoverCounter(carousel.currentPage, uiState.images.size, backdrop, place)
        RoundIconButton(
            icon = AppIcon.Back,
            contentDescription = stringResource(DesignSystemR.string.ds_navigate_back),
            backdrop = backdrop,
            onClick = onBack,
            modifier = Modifier.padding(start = 4.dp, top = sizes.statusBar + 4.dp),
        )
    }
}

/** The glass over the page: it is drawn again when the header, a tab or an image moves. */
@Composable
private fun rememberPageBackdrop(
    place: HeaderPlace,
    scrolls: ImmutableList<ScrollState>,
    tabs: PagerState,
    carousel: PagerState,
): GlassBackdrop =
    rememberGlassBackdrop {
        listOf(
            place.state.foldedPx,
            scrolls[tabs.currentPage].value,
            tabs.currentPage,
            tabs.currentPageOffsetFraction,
            carousel.currentPage,
            carousel.currentPageOffsetFraction,
        )
    }

@Suppress("LongParameterList") // What a tab shows, and where it is in the pane.
@Composable
private fun TabPage(
    tab: VnDetailsTab,
    uiState: VnDetailsUiState,
    scroll: ScrollState,
    place: HeaderPlace,
    sizes: PaneSizes,
    onRefresh: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    val summary = uiState.summary
    val messageId = tab.notAvailableId()
    when {
        messageId != null -> {
            StatePage(scroll, place, sizes) {
                EmptyState(
                    title = stringResource(R.string.vndetails_not_available_title),
                    message = stringResource(messageId),
                    icon = AppIcon.Info,
                )
            }
        }

        uiState.status == VnDetailsStatus.Loading -> {
            TextPage(scroll, sizes) { SummarySkeleton(it) }
        }

        summary != null -> {
            TextPage(scroll, sizes) {
                SummaryContent(summary, uiState.areSpoilersShown, uiState.failure, onRefresh, onOpenLink, it)
            }
        }

        else -> {
            StatePage(scroll, place, sizes) { MissingPage(uiState.failure, onRefresh) }
        }
    }
}

/** The message of a tab that lot L9 fills. Null for the Summary. */
private fun VnDetailsTab.notAvailableId(): Int? =
    when (this) {
        VnDetailsTab.Summary -> null
        VnDetailsTab.Tags -> R.string.vndetails_not_available_tags
        VnDetailsTab.Relations -> R.string.vndetails_not_available_relations
        VnDetailsTab.Characters -> R.string.vndetails_not_available_characters
        VnDetailsTab.Releases -> R.string.vndetails_not_available_releases
        VnDetailsTab.Staff -> R.string.vndetails_not_available_staff
    }

/** A column that scrolls behind the capsule and ends above the panel. */
@Composable
private fun TextPage(
    scroll: ScrollState,
    sizes: PaneSizes,
    content: @Composable (Modifier) -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(top = CAPSULE_HEIGHT, bottom = sizes.covered),
        contentAlignment = Alignment.TopCenter,
    ) {
        content(Modifier.widthIn(max = SummaryMaxWidth).padding(PagePadding))
    }
}

/**
 * A state in the middle of the area between the header and the panel. The state scrolls its own text; the scroll around
 * it folds the header and starts the pull gesture.
 */
@Composable
private fun StatePage(
    scroll: ScrollState,
    place: HeaderPlace,
    sizes: PaneSizes,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(top = CAPSULE_HEIGHT)
                // The area is shorter than the pane: without this, it is centred in the pane, under the panel.
                .wrapContentHeight(align = Alignment.Top)
                .layout { measurable, constraints ->
                    val height = (sizes.height - sizes.covered).toPx() - place.bottomPx
                    val fixed = Constraints.fixed(constraints.maxWidth, height.roundToInt().coerceAtLeast(0))
                    val placeable = measurable.measure(fixed)
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                },
    ) {
        content()
    }
}

/** Without a [failure], VNDB has answered that the VN does not exist. */
@Composable
private fun MissingPage(
    failure: VnDetailsFailureUi?,
    onRetry: () -> Unit,
) {
    val retry = StateAction(stringResource(R.string.vndetails_retry), onRetry)
    when {
        failure == null -> {
            ErrorState(
                title = stringResource(R.string.vndetails_not_found_title),
                message = stringResource(R.string.vndetails_not_found_message),
            )
        }

        failure.isOffline -> {
            OfflineState(title = failure.title.asString(), message = failure.message.asString(), action = retry)
        }

        else -> {
            ErrorState(title = failure.title.asString(), message = failure.message.asString(), action = retry)
        }
    }
}

/** The pull gesture, around the folding of the header: it starts only when the header is expanded. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefreshableBox(
    uiState: VnDetailsUiState,
    onRefresh: () -> Unit,
    indicatorTop: Dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    val scope = rememberCoroutineScope()
    // The other refreshes have their own sign, the shimmer or the bar: `isRefreshing` stays false.
    val keepsIndicator = uiState.status == VnDetailsStatus.Content && !uiState.isUpdating
    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = {
            onRefresh()
            if (!keepsIndicator) scope.launch { state.animateToHidden() }
        },
        modifier = Modifier.fillMaxSize(),
        state = state,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = uiState.isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = indicatorTop),
            )
        },
        content = content,
    )
}

private fun previewPlatform(
    name: String,
    family: PlatformFamily,
) = PlatformUi(UiText.Plain(name), family)

private fun previewLanguage(
    name: String,
    flag: String,
) = LanguageUi(UiText.Plain(name), flag)

private fun previewText(text: String) =
    FormattedTextUi(persistentListOf(TextPassageUi(persistentListOf(TextRunUi(text)))))

private const val PREVIEW_VOTES = 11_748

private val previewSummary =
    VnDetailsSummaryUi(
        title = "CLANNAD",
        otherTitles = "클라나드",
        aliases = UiText.Resource(R.string.vndetails_aliases, persistentListOf("クラナド, 团子大家族")),
        developers = UiText.Resource(R.string.vndetails_developers, persistentListOf("Key")),
        tiles =
            persistentListOf(
                InfoTileUi(UiText.Plain("2004-04-28"), UiText.Resource(R.string.vndetails_released)),
                InfoTileUi(UiText.Plain("78h 14m"), UiText.Plain("Very long")),
                InfoTileUi(
                    value = UiText.Plain("8.73"),
                    label = UiText.Plural(R.plurals.vndetails_votes, PREVIEW_VOTES, persistentListOf("11,748")),
                    level = InfoLevelUi(fraction = 0.873f, tone = VoteTone.High),
                ),
                InfoTileUi(
                    value = UiText.Plain("78%"),
                    label = UiText.Resource(R.string.vndetails_popularity),
                    level = InfoLevelUi(fraction = 0.78f, tone = VoteTone.High),
                ),
            ),
        description =
            previewText(
                "Just 200 meters from the school gate, I find myself standing still, sighing as I gaze up at the " +
                    "sky.\n\nBeyond lies the school gate, and I can't help but wonder who in their right mind would " +
                    "choose to place it in such a location. The slope in front of it stretches out like an unending " +
                    "nightmare, and I have to climb it every day.",
            ),
        platforms =
            persistentListOf(
                previewPlatform("Windows", PlatformFamily.Windows),
                previewPlatform("Apple iProduct", PlatformFamily.Apple),
                previewPlatform("Android", PlatformFamily.Android),
                previewPlatform("PlayStation 2", PlatformFamily.Sony),
                previewPlatform("Nintendo Switch", PlatformFamily.Nintendo),
                previewPlatform("Xbox 360", PlatformFamily.Microsoft),
                previewPlatform("Other (mobile)", PlatformFamily.Other),
            ),
        languages =
            persistentListOf(
                previewLanguage("English", "\uD83C\uDDEC\uD83C\uDDE7"),
                previewLanguage("French", "\uD83C\uDDEB\uD83C\uDDF7"),
                previewLanguage("Japanese", "\uD83C\uDDEF\uD83C\uDDF5"),
            ),
        links =
            persistentListOf(
                LinkUi("Official website", "https://example.org"),
                LinkUi("Steam", "https://example.org/steam"),
                LinkUi("Wikidata", "https://example.org/wikidata"),
            ),
    )

private val previewImages: ImmutableList<VnDetailsImageUi> =
    List(size = 11) {
        VnDetailsImageUi("", "", UiText.Resource(R.string.vndetails_cover), aspectRatio = 1f, isHidden = false)
    }.toImmutableList()

private val previewContent =
    VnDetailsUiState(
        status = VnDetailsStatus.Content,
        images = previewImages,
        summary = previewSummary,
        panel = previewListed,
    )

private fun previewOffline(messageId: Int) =
    VnDetailsFailureUi(
        isOffline = true,
        title = UiText.Resource(R.string.vndetails_offline_title),
        message = UiText.Resource(messageId),
    )

/** No image and no value. */
private val previewBare =
    VnDetailsUiState(
        status = VnDetailsStatus.Content,
        summary =
            VnDetailsSummaryUi(
                title = "A visual novel without anything",
                otherTitles = null,
                aliases = null,
                developers = null,
                tiles =
                    persistentListOf(
                        InfoTileUi(
                            UiText.Resource(R.string.vndetails_unknown),
                            UiText.Resource(R.string.vndetails_released),
                        ),
                        InfoTileUi(
                            UiText.Resource(R.string.vndetails_unknown),
                            UiText.Resource(R.string.vndetails_length),
                        ),
                        InfoTileUi(
                            value = UiText.Resource(R.string.vndetails_no_rating),
                            label = UiText.Plural(R.plurals.vndetails_votes, 0, persistentListOf("0")),
                        ),
                        InfoTileUi(
                            value = UiText.Resource(R.string.vndetails_percent, persistentListOf("0")),
                            label = UiText.Resource(R.string.vndetails_popularity),
                            level = InfoLevelUi(fraction = 0f, tone = null),
                        ),
                    ),
                description = null,
                platforms = persistentListOf(),
                languages = persistentListOf(),
                links = persistentListOf(),
            ),
        panel = previewListed,
    )

@PreviewLightDark
@Composable
private fun VnDetailsScreenContent() = PreviewOfPage(previewContent)

@PreviewLightDark
@Composable
private fun VnDetailsScreenBare() = PreviewOfPage(previewBare)

@PreviewLightDark
@Composable
private fun VnDetailsScreenLoading() =
    PreviewOfPage(VnDetailsUiState(status = VnDetailsStatus.Loading, panel = previewListed))

@PreviewLightDark
@Composable
private fun VnDetailsScreenOffline() =
    PreviewOfPage(
        VnDetailsUiState(
            status = VnDetailsStatus.Failed,
            failure = previewOffline(R.string.vndetails_offline_message),
            panel = previewListed,
        ),
    )

@PreviewLightDark
@Composable
private fun VnDetailsScreenOfflineWithCopy() =
    PreviewOfPage(previewContent.copy(failure = previewOffline(R.string.vndetails_outdated_message)))

@PreviewLightDark
@Composable
private fun VnDetailsScreenNotFound() =
    PreviewOfPage(VnDetailsUiState(status = VnDetailsStatus.NotFound, panel = previewListed))

@Preview(name = "Light", widthDp = 248, heightDp = 800)
@Preview(name = "Dark", widthDp = 248, heightDp = 800, uiMode = PREVIEW_NIGHT)
@Composable
private fun VnDetailsScreenNarrow() = PreviewOfPage(previewContent)

@Preview(name = "Light", widthDp = 320, heightDp = 640, fontScale = 2f)
@Preview(name = "Dark", widthDp = 320, heightDp = 640, fontScale = 2f, uiMode = PREVIEW_NIGHT)
@Composable
private fun VnDetailsScreenLargeFont() = PreviewOfPage(previewContent)

@Preview(name = "Light", apiLevel = 36, wallpaper = Wallpapers.GREEN_DOMINATED_EXAMPLE)
@Preview(name = "Dark", apiLevel = 36, wallpaper = Wallpapers.GREEN_DOMINATED_EXAMPLE, uiMode = PREVIEW_NIGHT)
@Composable
private fun VnDetailsScreenDynamicColors() = PreviewOfPage(previewContent, dynamicColor = true)

@Composable
private fun PreviewOfPage(
    uiState: VnDetailsUiState,
    dynamicColor: Boolean = false,
) {
    VndbaTheme(dynamicColor = dynamicColor) {
        VnDetailsScreen(
            uiState = uiState,
            onBack = {},
            onOpenLogin = {},
            onOpenLink = {},
            onRefresh = {},
            onSaveImage = { _, _ -> },
            onOpenSavedImage = {},
            onShareImage = { _, _ -> },
            onMessageShown = {},
        )
    }
}
