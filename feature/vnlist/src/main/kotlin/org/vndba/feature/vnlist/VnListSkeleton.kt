package org.vndba.feature.vnlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.vndba.domain.designsystem.card.VnCardPlaceholder
import org.vndba.domain.designsystem.card.areCardsCompact
import org.vndba.domain.designsystem.components.TopFade
import org.vndba.domain.designsystem.loading.ShimmerBox
import org.vndba.domain.designsystem.theme.VndbaTheme

private const val PLACEHOLDER_COUNT = 12

/**
 * The loading, in the shape of the field and of the cards, at their place: nothing moves when the cards arrive. The
 * first synchronisation also shows the banners and says what it does.
 *
 * The field is the first item of the list: it is translucent, so a fixed one would show the cards that scroll under it.
 */
@Suppress("LongParameterList") // The state of the list has a default: only a preview gives it, to show the scroll.
@Composable
internal fun VnListSkeleton(
    uiState: VnListUiState,
    onOpenLogin: () -> Unit,
    onOpenTokens: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    // Its own state, so that the saved position of the cards is not lost behind the placeholders.
    listState: LazyListState = rememberLazyListState(),
) {
    val isFirstSync = uiState.status == VnListScreenStatus.FirstSync
    val loading = stringResource(R.string.vnlist_loading)
    StayAtTopWhenBannersChange(listState, uiState)
    val fieldHeight = fieldPlaceholderHeight()
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        val top = innerPadding.calculateTopPadding()
        BoxWithConstraints(modifier = Modifier.fillMaxSize().consumeWindowInsets(innerPadding)) {
            val isCompact = areCardsCompact(maxWidth)
            RefreshableBox(uiState, onRefresh, indicatorTop = top + fieldHeight + ListGap * 2) {
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .then(if (isFirstSync) Modifier else Modifier.semantics { contentDescription = loading }),
                    state = listState,
                    contentPadding = listPadding(top, bottom = innerPadding.calculateBottomPadding()),
                    verticalArrangement = Arrangement.spacedBy(ListGap),
                    userScrollEnabled = isFirstSync,
                ) {
                    item(key = "field", contentType = ListContentType.Field) { FilterFieldPlaceholder(fieldHeight) }
                    if (isFirstSync) {
                        banners(uiState, onOpenLogin, onOpenTokens, onRefresh)
                        item(key = "first_sync", contentType = ListContentType.Line) {
                            ListLine(stringResource(R.string.vnlist_first_sync_title))
                        }
                    }
                    items(PLACEHOLDER_COUNT, contentType = { ListContentType.Placeholder }) {
                        VnCardPlaceholder(isCompact)
                    }
                }
            }
            TopFade()
        }
    }
}

/** The height is the one of `SearchField` at every font scale. */
@Composable
private fun fieldPlaceholderHeight(): Dp = with(LocalDensity.current) { maxOf(56.dp, 24.sp.toDp() + 32.dp) }

/** The space under it is the one of the field, which the gap of the list completes. */
@Composable
private fun FilterFieldPlaceholder(height: Dp) {
    ShimmerBox(modifier = Modifier.padding(bottom = ListGap).fillMaxWidth().height(height), shape = CircleShape)
}

@PreviewLightDark
@Composable
private fun VnListSkeletonLoading() = PreviewOf(VnListScreenStatus.Loading)

@PreviewLightDark
@Composable
private fun VnListSkeletonFirstSync() = PreviewOf(VnListScreenStatus.FirstSync)

/** The first synchronisation scrolls: nothing stays over the cards. */
@PreviewLightDark
@Composable
private fun VnListSkeletonScrolled() =
    PreviewOf(VnListScreenStatus.FirstSync, rememberLazyListState(initialFirstVisibleItemIndex = 2))

@Composable
private fun PreviewOf(
    status: VnListScreenStatus,
    listState: LazyListState = rememberLazyListState(),
) {
    VndbaTheme(dynamicColor = false) {
        VnListSkeleton(
            uiState = VnListUiState(status, tokenPageUrl = ""),
            onOpenLogin = {},
            onOpenTokens = {},
            onRefresh = {},
            listState = listState,
        )
    }
}
