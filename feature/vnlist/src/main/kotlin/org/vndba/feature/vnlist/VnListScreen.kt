@file:Suppress("TooManyFunctions") // One function per block of the screen, and its nine previews.

package org.vndba.feature.vnlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import org.vndba.domain.designsystem.components.AppTopBar
import org.vndba.domain.designsystem.components.StatusBanner
import org.vndba.domain.designsystem.components.StatusBannerTone
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.loading.LoadingBar
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.state.EmptyState
import org.vndba.domain.designsystem.state.ErrorState
import org.vndba.domain.designsystem.state.OfflineState
import org.vndba.domain.designsystem.state.StateAction
import org.vndba.domain.designsystem.theme.VndbaTheme

private val BannerPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)

/** The My VN list screen. It has a Scaffold and no ViewModel (ARCH-STATE-9); the Scaffold applies the insets (UI-1). */
@Composable
fun VnListScreen(
    uiState: VnListUiState,
    onOpenLogin: () -> Unit,
    onOpenTokens: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { AppTopBar(title = stringResource(R.string.vnlist_title)) },
    ) { innerPadding ->
        when (uiState.status) {
            VnListScreenStatus.Loading -> {
                LoadingBar(modifier = Modifier.padding(innerPadding))
            }

            VnListScreenStatus.NotConnected -> {
                EmptyState(
                    title = stringResource(R.string.vnlist_not_connected_title),
                    message = stringResource(R.string.vnlist_not_connected_message),
                    icon = AppIcon.MyVnList,
                    action = StateAction(stringResource(R.string.vnlist_log_in), onOpenLogin),
                    modifier = Modifier.padding(innerPadding),
                )
            }

            VnListScreenStatus.TokenRejected -> {
                ErrorState(
                    title = stringResource(R.string.vnlist_rejected_title),
                    message = stringResource(R.string.vnlist_rejected_message),
                    action = StateAction(stringResource(R.string.vnlist_log_in_again), onOpenLogin),
                    modifier = Modifier.padding(innerPadding),
                )
            }

            VnListScreenStatus.FirstSync,
            VnListScreenStatus.FirstSyncFailed,
            VnListScreenStatus.Empty,
            VnListScreenStatus.Content,
            -> {
                RefreshableList(
                    uiState = uiState,
                    onOpenTokens = onOpenTokens,
                    onRefresh = onRefresh,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

/** What a connected user sees: the banners, then the body, which the pull gesture refreshes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefreshableList(
    uiState: VnListUiState,
    onOpenTokens: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showFailure = uiState.failure != null && uiState.status != VnListScreenStatus.FirstSyncFailed
    val listState = rememberLazyListState()
    StayAtTopWhenBannersChange(listState, showLimitedAccess = uiState.showLimitedAccess, showFailure = showFailure)
    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
            if (uiState.showLimitedAccess) {
                item(key = "limited") {
                    StatusBanner(
                        title = stringResource(R.string.vnlist_limited_title),
                        message = stringResource(R.string.vnlist_limited_message),
                        modifier = Modifier.padding(BannerPadding),
                        icon = AppIcon.Info,
                        action = StateAction(stringResource(R.string.vnlist_limited_action), onOpenTokens),
                    )
                }
            }
            if (uiState.failure != null && showFailure) {
                item(key = "failure") {
                    StatusBanner(
                        title = uiState.failure.title.asString(),
                        message = uiState.failure.message.asString(),
                        modifier = Modifier.padding(BannerPadding),
                        tone = StatusBannerTone.Error,
                        icon = if (uiState.failure.isOffline) AppIcon.Offline else AppIcon.Error,
                        action = StateAction(stringResource(R.string.vnlist_retry), onRefresh),
                    )
                }
            }
            item(key = "body") {
                Box(modifier = Modifier.fillParentMaxSize()) { ListBody(uiState = uiState, onRefresh = onRefresh) }
            }
        }
    }
}

/**
 * The list keeps its position by key: a banner added above the first visible item would stay out of sight. When the
 * user is at the top, the list stays there; when they have scrolled, nothing moves. The effect runs before the list is
 * measured again, so [listState] still has the position from before the change.
 */
@Composable
private fun StayAtTopWhenBannersChange(
    listState: LazyListState,
    showLimitedAccess: Boolean,
    showFailure: Boolean,
) {
    DisposableEffect(listState, showLimitedAccess, showFailure) {
        if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
            listState.requestScrollToItem(0)
        }
        onDispose { }
    }
}

@Composable
private fun ListBody(
    uiState: VnListUiState,
    onRefresh: () -> Unit,
) {
    when (uiState.status) {
        VnListScreenStatus.FirstSync -> {
            Column {
                LoadingBar()
                EmptyState(
                    title = stringResource(R.string.vnlist_first_sync_title),
                    message = stringResource(R.string.vnlist_first_sync_message),
                    icon = AppIcon.MyVnList,
                )
            }
        }

        VnListScreenStatus.FirstSyncFailed -> {
            uiState.failure?.let { FirstSyncFailed(failure = it, onRetry = onRefresh) }
        }

        VnListScreenStatus.Empty -> {
            EmptyState(
                title = stringResource(R.string.vnlist_empty_title),
                message = stringResource(R.string.vnlist_empty_message),
                icon = AppIcon.MyVnList,
            )
        }

        VnListScreenStatus.Content -> {
            ListSummary(count = uiState.count, detail = uiState.detail)
        }

        VnListScreenStatus.Loading,
        VnListScreenStatus.NotConnected,
        VnListScreenStatus.TokenRejected,
        -> {
            // `VnListScreen` shows these three without the list.
        }
    }
}

@Composable
private fun FirstSyncFailed(
    failure: VnListFailureUi,
    onRetry: () -> Unit,
) {
    val title = failure.title.asString()
    val message = failure.message.asString()
    val retry = StateAction(stringResource(R.string.vnlist_retry), onRetry)
    if (failure.isOffline) {
        OfflineState(title = title, message = message, action = retry)
    } else {
        ErrorState(title = title, message = message, action = retry)
    }
}

/** The number of entries and the age of the list, until lot L7 brings the list itself. */
@Composable
private fun ListSummary(
    count: UiText?,
    detail: UiText?,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        if (count != null) {
            Text(
                text = count.asString(),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
        }
        if (detail != null) {
            Text(
                text = detail.asString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * The detail pane of the list-detail scene while no detail is open. It has no top bar and handles the insets itself
 * (UI-1).
 */
@Composable
fun VnListDetailPlaceholder(modifier: Modifier = Modifier) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        EmptyState(
            title = stringResource(R.string.vnlist_detail_placeholder_title),
            modifier = Modifier.padding(innerPadding),
        )
    }
}

private val previewLastSynced = UiText.Resource(R.string.vnlist_last_synced, persistentListOf("14:32"))

private fun previewState(status: VnListScreenStatus) = VnListUiState(status, tokenPageUrl = "")

private val previewContent =
    previewState(VnListScreenStatus.Content).copy(
        count = UiText.Plural(R.plurals.vnlist_count, quantity = 527, args = persistentListOf("527")),
        detail = previewLastSynced,
    )

@PreviewLightDark
@Composable
private fun VnListScreenLoading() = PreviewOf(previewState(VnListScreenStatus.Loading))

@PreviewLightDark
@Composable
private fun VnListScreenNotConnected() = PreviewOf(previewState(VnListScreenStatus.NotConnected))

@PreviewLightDark
@Composable
private fun VnListScreenTokenRejected() = PreviewOf(previewState(VnListScreenStatus.TokenRejected))

@PreviewLightDark
@Composable
private fun VnListScreenEmpty() = PreviewOf(previewState(VnListScreenStatus.Empty))

@PreviewLightDark
@Composable
private fun VnListScreenFirstSync() = PreviewOf(previewState(VnListScreenStatus.FirstSync))

@PreviewLightDark
@Composable
private fun VnListScreenFirstSyncFailed() =
    PreviewOf(
        previewState(VnListScreenStatus.FirstSyncFailed).copy(
            failure =
                VnListFailureUi(
                    isOffline = true,
                    title = UiText.Resource(R.string.vnlist_failure_offline_title),
                    message = UiText.Resource(R.string.vnlist_first_sync_failed_message),
                ),
        ),
    )

@PreviewLightDark
@Composable
private fun VnListScreenContent() = PreviewOf(previewContent)

@PreviewLightDark
@Composable
private fun VnListScreenContentWithBanners() =
    PreviewOf(
        previewContent.copy(
            showLimitedAccess = true,
            failure =
                VnListFailureUi(
                    isOffline = false,
                    title = UiText.Resource(R.string.vnlist_failure_server_title),
                    message = previewLastSynced,
                ),
        ),
    )

@Composable
private fun PreviewOf(uiState: VnListUiState) {
    VndbaTheme(dynamicColor = false) {
        VnListScreen(uiState = uiState, onOpenLogin = {}, onOpenTokens = {}, onRefresh = {})
    }
}

@PreviewLightDark
@Composable
private fun VnListDetailPlaceholderPreview() {
    VndbaTheme(dynamicColor = false) { VnListDetailPlaceholder() }
}
