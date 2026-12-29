package org.vndba.feature.vnlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.vndba.domain.designsystem.card.VnCardPlaceholder
import org.vndba.domain.designsystem.loading.ShimmerBox

private const val PLACEHOLDER_COUNT = 12

/**
 * The loading, in the shape of the field and of the cards, at their place: nothing moves when the cards arrive. The
 * first synchronisation also shows the banners and says what it does.
 */
@Composable
internal fun VnListSkeleton(
    uiState: VnListUiState,
    onOpenLogin: () -> Unit,
    onOpenTokens: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Its own state, so that the saved position of the cards is not lost behind the placeholders.
    val listState = rememberLazyListState()
    val isFirstSync = uiState.status == VnListScreenStatus.FirstSync
    val loading = stringResource(R.string.vnlist_loading)
    StayAtTopWhenBannersChange(listState, uiState)
    Scaffold(modifier = modifier.fillMaxSize(), topBar = { FilterFieldPlaceholder() }) { innerPadding ->
        val top = innerPadding.calculateTopPadding()
        BoxWithConstraints(modifier = Modifier.fillMaxSize().consumeWindowInsets(innerPadding)) {
            val isCompact = isCompactList(maxWidth)
            RefreshableBox(uiState, onRefresh, indicatorTop = top) {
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
        }
    }
}

/** The height is the one of `SearchField` at every font scale. */
@Composable
private fun FilterFieldPlaceholder() {
    val height = with(LocalDensity.current) { maxOf(56.dp, 24.sp.toDp() + 32.dp) }
    Box(modifier = Modifier.statusBarsPadding().padding(horizontal = ListSidePadding, vertical = ListGap)) {
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(height), shape = CircleShape)
    }
}
