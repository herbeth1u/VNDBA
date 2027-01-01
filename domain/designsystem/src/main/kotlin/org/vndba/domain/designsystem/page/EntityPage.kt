@file:Suppress("TooManyFunctions") // One function per part of the layout, and its previews.

package org.vndba.domain.designsystem.page

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.vndba.core.ui.components.LoadingBar
import org.vndba.core.ui.glass.GlassBackdrop
import org.vndba.core.ui.glass.glassSource
import org.vndba.core.ui.glass.rememberGlassBackdrop
import org.vndba.core.ui.sheet.PaneSheet
import org.vndba.domain.designsystem.R
import org.vndba.domain.designsystem.components.RoundIconButton
import org.vndba.domain.designsystem.components.StatusBanner
import org.vndba.domain.designsystem.components.StatusBannerTone
import org.vndba.domain.designsystem.components.TopFade
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.loading.ShimmerBox
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.state.ErrorState
import org.vndba.domain.designsystem.state.OfflineState
import org.vndba.domain.designsystem.state.StateAction
import org.vndba.domain.designsystem.theme.VndbaTheme

/** Text screens cap their content width (`UI-7`). The cap includes the padding. */
private val PageMaxWidth = 640.dp
private val PagePadding = 16.dp
private val ItemGap = 8.dp

/** Between an edge and the target of a round button. */
private val ButtonMargin = 4.dp

/** Under the status bar: the target of the round buttons with its margin, and 8 dp. */
private val ContentTop = ButtonMargin + 48.dp + 8.dp

/**
 * The layout of a page that has one list: the round buttons, the fade, the states, the banner and the sheet.
 *
 * [content] is the list of the status `Content`. It gets whether the page is narrow, and what opens the sheet.
 */
@Suppress("LongParameterList") // The contract of lot L9, block 11.
@Composable
fun EntityPage(
    status: PageStatus,
    isRefreshing: Boolean,
    isUpdating: Boolean,
    failure: PageFailureUi?,
    notFoundTitle: String,
    notFoundMessage: String,
    options: PageOptionsUi,
    optionsActions: PageOptionsActions,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    loading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.(isNarrow: Boolean, onOpenOptions: () -> Unit) -> Unit,
) {
    var isSheetOpen by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val backdrop =
        rememberGlassBackdrop { listOf(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) }
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        val top = innerPadding.calculateTopPadding()
        val bottom = innerPadding.calculateBottomPadding()
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(innerPadding).clipToBounds(),
        ) {
            val side = maxOf((maxWidth - PageMaxWidth) / 2, 0.dp) + PagePadding
            val isNarrow = isNarrow(maxWidth - side * 2)
            RefreshableBox(
                isRefreshing = isRefreshing,
                keepsIndicator = status == PageStatus.Content && !isUpdating,
                onRefresh = onRefresh,
                indicatorTop = top,
            ) {
                PageList(
                    state = listState,
                    backdrop = backdrop,
                    padding = PaddingValues(side, top = top + ContentTop, end = side, bottom = bottom + PagePadding),
                ) {
                    when (status) {
                        PageStatus.Loading -> {
                            item(key = "loading", contentType = "loading") { loading() }
                        }

                        PageStatus.Content -> {
                            failure?.let {
                                item(key = "failure", contentType = "failure") { OutdatedBanner(it, onRefresh) }
                            }
                            content(isNarrow) { isSheetOpen = true }
                        }

                        PageStatus.Failed -> {
                            missingPage(failure, notFoundTitle, notFoundMessage, onRefresh)
                        }

                        PageStatus.NotFound -> {
                            missingPage(failure = null, notFoundTitle, notFoundMessage, onRefresh)
                        }
                    }
                }
            }
            TopFade()
            if (isUpdating) LoadingBar(Modifier.padding(top = top))
            PageButtons(
                hasOptions = status != PageStatus.NotFound,
                top = top + ButtonMargin,
                backdrop = backdrop,
                onBack = onBack,
                onOpenOptions = { isSheetOpen = true },
            )
            PaneSheet(isSheetOpen, onDismiss = { isSheetOpen = false }, topInset = top, bottomInset = bottom) {
                PageOptionsContent(options, optionsActions)
            }
        }
    }
}

@Composable
private fun PageList(
    state: LazyListState,
    backdrop: GlassBackdrop,
    padding: PaddingValues,
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().glassSource(backdrop).background(MaterialTheme.colorScheme.surface),
        state = state,
        contentPadding = padding,
        verticalArrangement = Arrangement.spacedBy(ItemGap),
        content = content,
    )
}

@Composable
private fun BoxScope.PageButtons(
    hasOptions: Boolean,
    top: Dp,
    backdrop: GlassBackdrop,
    onBack: () -> Unit,
    onOpenOptions: () -> Unit,
) {
    RoundIconButton(
        icon = AppIcon.Back,
        contentDescription = stringResource(R.string.ds_navigate_back),
        backdrop = backdrop,
        onClick = onBack,
        modifier = Modifier.padding(start = ButtonMargin, top = top),
    )
    if (hasOptions) {
        RoundIconButton(
            icon = AppIcon.Tune,
            contentDescription = stringResource(R.string.ds_options),
            backdrop = backdrop,
            onClick = onOpenOptions,
            modifier = Modifier.align(Alignment.TopEnd).padding(end = ButtonMargin, top = top),
        )
    }
}

private fun LazyListScope.missingPage(
    failure: PageFailureUi?,
    notFoundTitle: String,
    notFoundMessage: String,
    onRetry: () -> Unit,
) {
    item(key = "state", contentType = "state") {
        Box(modifier = Modifier.fillParentMaxSize()) {
            MissingPage(failure, notFoundTitle, notFoundMessage, onRetry)
        }
    }
}

/** The page is a copy that could not be brought up to date. */
@Composable
private fun OutdatedBanner(
    failure: PageFailureUi,
    onRetry: () -> Unit,
) {
    StatusBanner(
        title = failure.title.asString(),
        message = failure.message.asString(),
        tone = StatusBannerTone.Error,
        icon = if (failure.isOffline) AppIcon.Offline else AppIcon.Error,
        action = StateAction(stringResource(R.string.ds_retry), onRetry),
    )
}

/** Without a [failure], VNDB has answered that the page does not exist. */
@Composable
private fun MissingPage(
    failure: PageFailureUi?,
    notFoundTitle: String,
    notFoundMessage: String,
    onRetry: () -> Unit,
) {
    val retry = StateAction(stringResource(R.string.ds_retry), onRetry)
    when {
        failure == null -> {
            ErrorState(title = notFoundTitle, message = notFoundMessage)
        }

        failure.isOffline -> {
            OfflineState(title = failure.title.asString(), message = failure.message.asString(), action = retry)
        }

        else -> {
            ErrorState(title = failure.title.asString(), message = failure.message.asString(), action = retry)
        }
    }
}

/** Without [keepsIndicator], the refresh has its own sign, the shimmer or the bar: the one of the gesture goes away. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefreshableBox(
    isRefreshing: Boolean,
    keepsIndicator: Boolean,
    onRefresh: () -> Unit,
    indicatorTop: Dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    val scope = rememberCoroutineScope()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            onRefresh()
            if (!keepsIndicator) scope.launch { state.animateToHidden() }
        },
        modifier = Modifier.fillMaxSize(),
        state = state,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = indicatorTop),
            )
        },
        content = content,
    )
}

private val PreviewFailure =
    PageFailureUi(isOffline = true, UiText.Plain("No connection"), UiText.Plain("This page may be out of date."))

@Composable
private fun PreviewOfPage(
    status: PageStatus,
    failure: PageFailureUi? = null,
    isUpdating: Boolean = false,
) {
    VndbaTheme(dynamicColor = false) {
        EntityPage(
            status = status,
            isRefreshing = false,
            isUpdating = isUpdating,
            failure = failure,
            notFoundTitle = "Character not found",
            notFoundMessage = "VNDB has no character with this identifier.",
            options = PreviewOptions,
            optionsActions = PreviewOptionsActions,
            onBack = {},
            onRefresh = {},
            loading = { ShimmerBox(Modifier.fillMaxWidth().height(168.dp), RoundedCornerShape(12.dp)) },
        ) { isNarrow, _ ->
            item { Portrait(portrait = null) }
            items(PREVIEW_ROWS) {
                FactRow(FactUi(UiText.Plain("Label ${it + 1}"), UiText.Plain("Value")), isNarrow)
            }
            item { Text(text = "The end of the page") }
        }
    }
}

private const val PREVIEW_ROWS = 12

@PreviewLightDark
@Composable
private fun EntityPagePreview() = PreviewOfPage(PageStatus.Content, isUpdating = true)

@PreviewLightDark
@Composable
private fun EntityPageOutdated() = PreviewOfPage(PageStatus.Content, PreviewFailure)

@PreviewLightDark
@Composable
private fun EntityPageLoading() = PreviewOfPage(PageStatus.Loading)

@PreviewLightDark
@Composable
private fun EntityPageFailed() = PreviewOfPage(PageStatus.Failed, PreviewFailure)

@PreviewLightDark
@Composable
private fun EntityPageNotFound() = PreviewOfPage(PageStatus.NotFound)
