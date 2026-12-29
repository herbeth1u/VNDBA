@file:Suppress("TooManyFunctions") // One function per block of the screen, and its previews.

package org.vndba.feature.vnlist

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import org.vndba.data.vnlist.model.SortDirection
import org.vndba.data.vnlist.model.VnListStatus
import org.vndba.data.vnlist.model.WishlistGroup
import org.vndba.domain.designsystem.card.LabelTone
import org.vndba.domain.designsystem.card.VnCardLabelUi
import org.vndba.domain.designsystem.card.VnCardUi
import org.vndba.domain.designsystem.card.VnCardVoteUi
import org.vndba.domain.designsystem.card.VoteTone
import org.vndba.domain.designsystem.components.AppTopBar
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.panel.rememberFloatingPanelState
import org.vndba.domain.designsystem.state.EmptyState
import org.vndba.domain.designsystem.state.ErrorState
import org.vndba.domain.designsystem.state.OfflineState
import org.vndba.domain.designsystem.state.StateAction
import org.vndba.domain.designsystem.theme.VndbaTheme

private val BannerPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)

/**
 * The My VN list screen. It has no ViewModel (ARCH-STATE-9). Each of its three forms has a Scaffold, which applies the
 * insets (UI-1): the list, its skeleton, and a message under a title bar.
 */
@Suppress("LongParameterList") // The signature is the contract of lot L7.
@Composable
fun VnListScreen(
    uiState: VnListUiState,
    query: TextFieldState,
    onOpenLogin: () -> Unit,
    onOpenTokens: () -> Unit,
    onRefresh: () -> Unit,
    onPanelAction: (VnListPanelAction) -> Unit,
    onClearTextAndFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState.status) {
        VnListScreenStatus.Loading, VnListScreenStatus.FirstSync -> {
            VnListSkeleton(
                uiState = uiState,
                onOpenLogin = onOpenLogin,
                onOpenTokens = onOpenTokens,
                onRefresh = onRefresh,
                modifier = modifier,
            )
        }

        VnListScreenStatus.Content -> {
            VnListContent(
                uiState = uiState,
                query = query,
                onOpenLogin = onOpenLogin,
                onOpenTokens = onOpenTokens,
                onRefresh = onRefresh,
                onPanelAction = onPanelAction,
                onClearTextAndFilters = onClearTextAndFilters,
                modifier = modifier,
            )
        }

        VnListScreenStatus.NotConnected,
        VnListScreenStatus.TokenRejected,
        VnListScreenStatus.FirstSyncFailed,
        VnListScreenStatus.Empty,
        -> {
            VnListMessage(
                uiState = uiState,
                onOpenLogin = onOpenLogin,
                onOpenTokens = onOpenTokens,
                onRefresh = onRefresh,
                modifier = modifier,
            )
        }
    }
}

/** What the screen shows under its title bar when there is no list. */
@Composable
private fun VnListMessage(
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

            else -> {
                RefreshableMessage(
                    uiState = uiState,
                    onOpenLogin = onOpenLogin,
                    onOpenTokens = onOpenTokens,
                    onRefresh = onRefresh,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

/** An empty list or a first synchronisation that failed: the banners, then the message, which a pull refreshes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefreshableMessage(
    uiState: VnListUiState,
    onOpenLogin: () -> Unit,
    onOpenTokens: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    StayAtTopWhenBannersChange(listState, uiState)
    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
            banners(uiState, onOpenLogin, onOpenTokens, onRefresh, Modifier.padding(BannerPadding))
            item(key = "body", contentType = ListContentType.Message) {
                Box(modifier = Modifier.fillParentMaxSize()) {
                    if (uiState.status == VnListScreenStatus.FirstSyncFailed) {
                        uiState.failure?.let { FirstSyncFailed(failure = it, onRetry = onRefresh) }
                    } else {
                        EmptyState(
                            title = stringResource(R.string.vnlist_empty_title),
                            message = stringResource(R.string.vnlist_empty_message),
                            icon = AppIcon.MyVnList,
                        )
                    }
                }
            }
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

/** The dark theme of a preview that sets its own size and font scale. */
private const val PREVIEW_NIGHT = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL

private val previewLastSynced = UiText.Resource(R.string.vnlist_last_synced, persistentListOf("14:32"))

private fun previewState(status: VnListScreenStatus) = VnListUiState(status, tokenPageUrl = "")

private fun previewCard(
    id: Int,
    title: String,
    year: String,
    vote: VnCardVoteUi?,
    vararg labels: VnCardLabelUi,
) = VnCardUi(
    id = "v$id",
    title = title,
    info = UiText.Resource(R.string.vnlist_date_length_3, persistentListOf(year)),
    compactInfo = UiText.Resource(R.string.vnlist_date_length_name_3, persistentListOf(year)),
    coverUrl = null,
    isCoverBlurred = false,
    vote = vote,
    labels = labels.toList().toImmutableList(),
    compactLabels = labels.filter { it.text !is UiText.Plain }.toImmutableList(),
)

private fun previewCustomLabel(name: String) = VnCardLabelUi(id = 12, UiText.Plain(name), LabelTone.Neutral)

private val previewCards =
    persistentListOf(
        previewCard(id = 4, "CLANNAD", "2004", VnCardVoteUi("8.7", VoteTone.High), VnListStatus.Finished.label()),
        previewCard(
            id = 7,
            "Imouto Watashi, Donna Koto Datte Dekiru yo, with a title that goes on after its second line",
            "2003",
            VnCardVoteUi("5", VoteTone.Medium),
            VnListStatus.Stalled.label(),
            WishlistGroup.Wishlist.label(),
            previewCustomLabel("Wishlist-Low"),
        ),
        previewCard(
            id = 11,
            "Nagagutsu o Haita Deco",
            "2007",
            VnCardVoteUi("3.5", VoteTone.Low),
            VnListStatus.Dropped.label(),
            WishlistGroup.Blacklist.label(),
        ),
        previewCard(
            id = 2002,
            "Steins;Gate",
            "2009",
            VnCardVoteUi("10", VoteTone.High),
            VnListStatus.Playing.label(),
            previewCustomLabel("Favourites"),
        ),
    )

private fun previewCount(
    quantity: Int,
    number: String,
) = UiText.Plural(R.plurals.vnlist_found, quantity, persistentListOf(number))

private val previewPanel =
    VnListPanelUi(
        countNumber = "1,250",
        count = previewCount(quantity = 1_250, number = "1,250"),
        activeFilters = null,
        sort = VnListSortOption.Status,
        direction = SortDirection.Ascending,
        status = null,
        wishlist = null,
        isAnyVoteSelected = false,
        isNoVoteSelected = false,
        voteNumbers = persistentSetOf(),
        customLabels =
            persistentListOf(
                VnListLabelUi(id = 10, name = "Wishlist-Low", isSelected = false),
                VnListLabelUi(id = 11, name = "Wishlist-Medium", isSelected = false),
                VnListLabelUi(id = 12, name = "Favourites", isSelected = false),
            ),
    )

@Suppress("MagicNumber") // The selected votes.
private val previewFilteredPanel =
    previewPanel.copy(
        countNumber = "48",
        count = previewCount(quantity = 48, number = "48"),
        activeFilters = UiText.Plural(R.plurals.vnlist_active_filters, quantity = 4, args = persistentListOf("4")),
        status = VnListStatus.Finished,
        voteNumbers = persistentSetOf(8, 9),
        customLabels =
            previewPanel.customLabels.map { it.copy(isSelected = it.name == "Favourites") }.toImmutableList(),
    )

private val previewContent =
    previewState(VnListScreenStatus.Content).copy(canRefresh = true, cards = previewCards, panel = previewPanel)

private val previewFilteredContent = previewContent.copy(panel = previewFilteredPanel)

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

@PreviewLightDark
@Composable
private fun VnListScreenExpired() = PreviewOf(previewContent.copy(canRefresh = false, showTokenRejected = true))

@PreviewLightDark
@Composable
private fun VnListScreenIncomplete() =
    PreviewOf(previewContent.copy(incomplete = UiText.Resource(R.string.vnlist_downloading_rest)))

@PreviewLightDark
@Composable
private fun VnListScreenNoResult() =
    PreviewOf(
        previewContent.copy(
            cards = persistentListOf(),
            panel = previewFilteredPanel.copy(countNumber = "0", count = previewCount(quantity = 0, number = "0")),
        ),
    )

@PreviewLightDark
@Composable
private fun VnListScreenPanel() = PreviewOfExpandedPanel()

@Preview(name = "Light", widthDp = 320, heightDp = 640, fontScale = 2f)
@Preview(name = "Dark", widthDp = 320, heightDp = 640, fontScale = 2f, uiMode = PREVIEW_NIGHT)
@Composable
private fun VnListScreenLargeFont() = PreviewOf(previewContent)

@Preview(name = "Light", widthDp = 320, heightDp = 640, fontScale = 2f)
@Preview(name = "Dark", widthDp = 320, heightDp = 640, fontScale = 2f, uiMode = PREVIEW_NIGHT)
@Composable
private fun VnListScreenPanelLargeFont() = PreviewOfExpandedPanel()

@Preview(name = "Light", widthDp = 298, heightDp = 800)
@Preview(name = "Dark", widthDp = 298, heightDp = 800, uiMode = PREVIEW_NIGHT)
@Composable
private fun VnListScreenNarrow() = PreviewOf(previewContent)

@Composable
private fun PreviewOf(uiState: VnListUiState) {
    VndbaTheme(dynamicColor = false) {
        VnListScreen(
            uiState = uiState,
            query = TextFieldState(),
            onOpenLogin = {},
            onOpenTokens = {},
            onRefresh = {},
            onPanelAction = {},
            onClearTextAndFilters = {},
        )
    }
}

@Composable
private fun PreviewOfExpandedPanel() {
    VndbaTheme(dynamicColor = false) {
        VnListContent(
            uiState = previewFilteredContent,
            query = TextFieldState(),
            onOpenLogin = {},
            onOpenTokens = {},
            onRefresh = {},
            onPanelAction = {},
            onClearTextAndFilters = {},
            panelState = rememberFloatingPanelState(initiallyExpanded = true),
        )
    }
}

@PreviewLightDark
@Composable
private fun VnListDetailPlaceholderPreview() {
    VndbaTheme(dynamicColor = false) { VnListDetailPlaceholder() }
}
