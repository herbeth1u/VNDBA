@file:Suppress("TooManyFunctions") // One function per layer of the screen, and the parts that the skeleton shares.

package org.vndba.feature.vnlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import org.vndba.core.ui.glass.GlassBackdrop
import org.vndba.core.ui.glass.glassSource
import org.vndba.core.ui.glass.rememberGlassBackdrop
import org.vndba.core.ui.panel.FloatingPanel
import org.vndba.core.ui.panel.FloatingPanelState
import org.vndba.core.ui.panel.rememberFloatingPanelState
import org.vndba.core.ui.scroller.FastScroller
import org.vndba.domain.designsystem.card.VnCard
import org.vndba.domain.designsystem.components.SearchField
import org.vndba.domain.designsystem.components.StatusBanner
import org.vndba.domain.designsystem.components.StatusBannerTone
import org.vndba.domain.designsystem.components.TopFade
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.state.EmptyState
import org.vndba.domain.designsystem.state.StateAction

/** Below this width of the list, multiplied by the font scale, the cards are compact. */
private val COMPACT_LIST_WIDTH = 310.dp

/** The space around the field, and between the items of the list. */
internal val ListSidePadding = 12.dp
internal val ListGap = 8.dp

/** One value per layout of an item, so that an item is reused only for the same layout (`ARCH-STATE-23`). */
internal enum class ListContentType { Field, Banner, Line, Card, Placeholder, Message }

/**
 * The list with its field, its fade, its fast scroller and its panel. The cards scroll behind the field and the status
 * bar, and the panel floats over their end. [panelState] is a parameter for the previews of an expanded panel.
 */
@Suppress("LongParameterList") // The callbacks of the contract of lot L7, block 8.
@Composable
internal fun VnListContent(
    uiState: VnListUiState,
    query: TextFieldState,
    onOpenLogin: () -> Unit,
    onOpenDetails: (String) -> Unit,
    onOpenTokens: () -> Unit,
    onRefresh: () -> Unit,
    onPanelAction: (VnListPanelAction) -> Unit,
    onClearTextAndFilters: () -> Unit,
    modifier: Modifier = Modifier,
    panelState: FloatingPanelState = rememberFloatingPanelState(),
) {
    val listState = rememberLazyListState()
    val backdrop = rememberListBackdrop(listState)
    val fieldScroll = remember(listState) { FilterFieldScroll(listState::topItemScroll) }
    val focusManager = LocalFocusManager.current
    StayAtTopWhenBannersChange(listState, uiState)
    GoToTopWhenSelectionChanges(listState, fieldScroll, uiState.selectionKey)
    LaunchedEffect(panelState.isExpanded) { if (panelState.isExpanded) focusManager.clearFocus() }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { FilterField(query, fieldScroll, backdrop) },
    ) { innerPadding ->
        val top = innerPadding.calculateTopPadding()
        val bottom = innerPadding.calculateBottomPadding()
        val headerHeight = with(LocalDensity.current) { panelState.headerHeightPx.toDp() }
        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .clipToBounds(),
        ) {
            val isCompact = isCompactList(maxWidth)
            RefreshableBox(uiState, onRefresh, indicatorTop = top) {
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .glassSource(backdrop)
                            // The glass has a background where there is no card.
                            .background(MaterialTheme.colorScheme.surface)
                            .nestedScroll(fieldScroll),
                    state = listState,
                    contentPadding = listPadding(top, bottom = headerHeight + bottom),
                    verticalArrangement = Arrangement.spacedBy(ListGap),
                ) {
                    banners(uiState, onOpenLogin, onOpenTokens, onRefresh)
                    entries(uiState, isCompact, onOpenDetails, onClearTextAndFilters)
                }
            }
            TopFade()
            if (uiState.cards.isNotEmpty()) {
                ListScroller(
                    state = listState,
                    indexLabels = uiState.indexLabels,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = top, bottom = headerHeight + bottom),
                )
            }
            uiState.panel?.let { panel ->
                // The panel adds the bottom inset to this height, and its header must stay below the field.
                FiltersPanel(panel, panelState, onPanelAction, maxHeight - top - bottom, bottomInset = bottom)
            }
        }
    }
}

/** The labels are looked up one at a time, when the thumb shows them. */
@Composable
private fun ListScroller(
    state: LazyListState,
    indexLabels: ImmutableList<UiText>,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    FastScroller(state, indexLabel = { indexLabels.getOrNull(it)?.asString(resources) }, modifier)
}

/** What the glass of the field shows: the list, whose scroll makes the glass draw again. */
@Composable
private fun rememberListBackdrop(listState: LazyListState): GlassBackdrop =
    rememberGlassBackdrop { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }

@Composable
private fun BoxScope.FiltersPanel(
    panel: VnListPanelUi,
    panelState: FloatingPanelState,
    onPanelAction: (VnListPanelAction) -> Unit,
    maxHeight: Dp,
    bottomInset: Dp,
) {
    FloatingPanel(
        state = panelState,
        title = stringResource(R.string.vnlist_panel_title),
        maxHeight = maxHeight,
        bottomInset = bottomInset,
        summary = { isStacked -> AdvancedFiltersSummary(panel, isStacked) },
        modifier = Modifier.align(Alignment.BottomCenter),
    ) {
        AdvancedFiltersContent(panel, onPanelAction)
    }
}

/** The line of an incomplete list, then the cards or the empty result. */
private fun LazyListScope.entries(
    uiState: VnListUiState,
    isCompact: Boolean,
    onOpenDetails: (String) -> Unit,
    onClearTextAndFilters: () -> Unit,
) {
    uiState.incomplete?.let {
        item(key = "incomplete", contentType = ListContentType.Line) { ListLine(it.asString()) }
    }
    items(uiState.cards, key = { it.id }, contentType = { ListContentType.Card }) { card ->
        VnCard(card, isCompact, onClick = { onOpenDetails(card.id) })
    }
    if (uiState.cards.isEmpty()) {
        item(key = "no_result", contentType = ListContentType.Message) {
            NoResult(onClearTextAndFilters, Modifier.fillParentMaxHeight())
        }
    }
}

/** The distance scrolled in the first item, or null when it is out of the screen. */
private fun LazyListState.topItemScroll(): Int? = firstVisibleItemScrollOffset.takeIf { firstVisibleItemIndex == 0 }

/** The field in place of the title bar, in glass. It moves with the list and never asks for the focus. */
@Composable
private fun FilterField(
    query: TextFieldState,
    fieldScroll: FilterFieldScroll,
    backdrop: GlassBackdrop,
) {
    val focusManager = LocalFocusManager.current
    val gapPx = with(LocalDensity.current) { ListGap.roundToPx() }
    Box(
        modifier =
            Modifier
                .offset { IntOffset(x = 0, y = fieldScroll.offsetPx) }
                .onSizeChanged { fieldScroll.travelPx = it.height - gapPx }
                .statusBarsPadding()
                .padding(horizontal = ListSidePadding, vertical = ListGap),
    ) {
        SearchField(
            state = query,
            placeholder = stringResource(R.string.vnlist_filter_placeholder),
            modifier = Modifier.onFocusChanged { if (it.hasFocus) fieldScroll.show() },
            leadingIcon = AppIcon.Filter,
            onSearch = { focusManager.clearFocus() },
            backdrop = backdrop,
        )
    }
}

@Composable
private fun NoResult(
    onClearTextAndFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        EmptyState(
            title = stringResource(R.string.vnlist_no_result_title),
            message = stringResource(R.string.vnlist_no_result_message),
            icon = AppIcon.Filter,
            action = StateAction(stringResource(R.string.vnlist_no_result_action), onClearTextAndFilters),
        )
    }
}

/** A change of the sort, of the filters or of the text shows the list from its start, without an animation. */
@Composable
private fun GoToTopWhenSelectionChanges(
    listState: LazyListState,
    fieldScroll: FilterFieldScroll,
    selectionKey: String,
) {
    // Saved, so that a recreated Activity does not move the list.
    var shownKey by rememberSaveable { mutableStateOf(selectionKey) }
    // Before the list is measured again: it would otherwise follow the key of its first visible card.
    DisposableEffect(listState, selectionKey) {
        if (shownKey != selectionKey) {
            shownKey = selectionKey
            listState.requestScrollToItem(0)
            fieldScroll.show()
        }
        onDispose { }
    }
}

/**
 * The list keeps its position by key: a banner added above the first visible item would stay out of sight. When the
 * user is at the top, the list stays there; when they have scrolled, nothing moves. The effect runs before the list is
 * measured again, so [listState] still has the position from before the change.
 */
@Composable
internal fun StayAtTopWhenBannersChange(
    listState: LazyListState,
    uiState: VnListUiState,
) {
    DisposableEffect(
        listState,
        uiState.showTokenRejected,
        uiState.showLimitedAccess,
        uiState.failure != null,
        uiState.incomplete != null,
    ) {
        if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
            listState.requestScrollToItem(0)
        }
        onDispose { }
    }
}

/**
 * The banners above the cards. The screens of lots L4 and L5 also use them, with their own padding in
 * [bannerModifier]. The failure of a first synchronisation is the body of its screen, not a banner.
 */
internal fun LazyListScope.banners(
    uiState: VnListUiState,
    onOpenLogin: () -> Unit,
    onOpenTokens: () -> Unit,
    onRefresh: () -> Unit,
    bannerModifier: Modifier = Modifier,
) {
    if (uiState.showTokenRejected) {
        item(key = "rejected", contentType = ListContentType.Banner) {
            StatusBanner(
                title = stringResource(R.string.vnlist_rejected_title),
                message = stringResource(R.string.vnlist_rejected_message),
                modifier = bannerModifier,
                tone = StatusBannerTone.Error,
                icon = AppIcon.Error,
                action = StateAction(stringResource(R.string.vnlist_log_in_again), onOpenLogin),
            )
        }
    }
    if (uiState.showLimitedAccess) {
        item(key = "limited", contentType = ListContentType.Banner) {
            StatusBanner(
                title = stringResource(R.string.vnlist_limited_title),
                message = stringResource(R.string.vnlist_limited_message),
                modifier = bannerModifier,
                icon = AppIcon.Info,
                action = StateAction(stringResource(R.string.vnlist_limited_action), onOpenTokens),
            )
        }
    }
    if (uiState.failure != null && uiState.status != VnListScreenStatus.FirstSyncFailed) {
        item(key = "failure", contentType = ListContentType.Banner) {
            StatusBanner(
                title = uiState.failure.title.asString(),
                message = uiState.failure.message.asString(),
                modifier = bannerModifier,
                tone = StatusBannerTone.Error,
                icon = if (uiState.failure.isOffline) AppIcon.Offline else AppIcon.Error,
                action = StateAction(stringResource(R.string.vnlist_retry), onRefresh),
            )
        }
    }
}

/** A line above the cards that says why some are missing. */
@Composable
internal fun ListLine(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodySmall,
    )
}

/** The pull gesture around a list that starts under the field, or a plain box when there is nothing to refresh. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RefreshableBox(
    uiState: VnListUiState,
    onRefresh: () -> Unit,
    indicatorTop: Dp,
    content: @Composable () -> Unit,
) {
    if (uiState.canRefresh) {
        val state = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
            state = state,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = state,
                    isRefreshing = uiState.isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = indicatorTop),
                )
            },
        ) {
            content()
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) { content() }
    }
}

/** The padding of the list and of its skeleton, whose first item is at the same place. */
internal fun listPadding(
    top: Dp,
    bottom: Dp,
): PaddingValues =
    PaddingValues(start = ListSidePadding, top = top + ListGap, end = ListSidePadding, bottom = bottom + ListGap)

@Composable
internal fun isCompactList(width: Dp): Boolean = width < COMPACT_LIST_WIDTH * LocalDensity.current.fontScale
