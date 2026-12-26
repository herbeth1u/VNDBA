package org.vndba.feature.vnlist

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import org.vndba.core.common.formatTimeOrDateTime
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.errorReportingExceptionHandler
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Session
import org.vndba.data.vnlist.VnListRepository
import org.vndba.data.vnlist.model.VnListSyncFailure
import org.vndba.data.vnlist.model.VnListSyncState
import org.vndba.data.vnlist.model.VnListSyncTrigger
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.vnlist.SyncVnListUseCase
import java.text.NumberFormat
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val STOP_TIMEOUT_MS = 5_000L

/** The indicator stays on the screen when `isRefreshing` goes to true and back to false between two frames. */
private val REFRESH_INDICATOR_MIN: Duration = 500.milliseconds

/** The state of My VN list: the session, the synchronisation and the number of local entries (lot L5). */
@Suppress("LongParameterList") // The signature is the contract of lot LT.
class VnListViewModel(
    sessionRepository: SessionRepository,
    vnListRepository: VnListRepository,
    remoteConfigRepository: RemoteConfigRepository,
    private val syncVnList: SyncVnListUseCase,
    private val clock: Clock,
    errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    private val exceptionHandler =
        errorReportingExceptionHandler(
            errorReporter = errorReporter,
            reportScope = CoroutineScope(viewModelScope.coroutineContext + dispatchers.io),
        )

    private val refreshing = MutableStateFlow(false)

    /** The texts are prepared here, not in [uiState]: a change of [refreshing] does not prepare them again. */
    private val content: Flow<ListContent> =
        combine(
            sessionRepository.session,
            vnListRepository.syncState,
            vnListRepository.observeEntryCount(),
        ) { session, syncState, entryCount ->
            when (session) {
                Session.NotConnected -> {
                    ListContent(VnListScreenStatus.NotConnected)
                }

                is Session.Expired -> {
                    ListContent(VnListScreenStatus.TokenRejected)
                }

                is Session.Connected -> {
                    connectedContent(session, syncState, entryCount, syncState.lastSyncedAt?.let(::lastSynced))
                }
            }
        }

    val uiState: StateFlow<VnListUiState> =
        combine(content, refreshing, remoteConfigRepository.config) { content, isRefreshing, config ->
            VnListUiState(
                status = content.status,
                isRefreshing = isRefreshing && content.canRefresh,
                showLimitedAccess = content.showLimitedAccess,
                failure = content.failure,
                count = content.count,
                detail = content.detail,
                tokenPageUrl = config.tokenPageUrl,
            )
        }.flowOn(dispatchers.io)
            .stateIn(
                scope = viewModelScope + exceptionHandler,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue =
                    VnListUiState(VnListScreenStatus.Loading, tokenPageUrl = RemoteConfig.Default.tokenPageUrl),
            )

    /** Pull-to-refresh and the "Retry" buttons. Ignored while a refresh asked by this function runs. */
    fun onRefresh() {
        if (!refreshing.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch(exceptionHandler + dispatchers.io) {
            val shown = launch { delay(REFRESH_INDICATOR_MIN) }
            try {
                syncVnList(VnListSyncTrigger.Manual)
            } finally {
                withContext(NonCancellable) { shown.join() }
                refreshing.update { false }
            }
        }
    }

    private fun lastSynced(syncedAt: Instant): UiText =
        UiText.Resource(
            R.string.vnlist_last_synced,
            persistentListOf(syncedAt.formatTimeOrDateTime(clock.instant(), ZoneId.systemDefault())),
        )
}

/** What the session, the synchronisation and the local entries give to [VnListUiState]. */
private data class ListContent(
    val status: VnListScreenStatus,
    val canRefresh: Boolean = false,
    val showLimitedAccess: Boolean = false,
    val failure: VnListFailureUi? = null,
    val count: UiText? = null,
    val detail: UiText? = null,
)

/** [lastSynced] is null while the local list is incomplete, which is never shown as complete (`L5-I20`). */
private fun connectedContent(
    session: Session.Connected,
    syncState: VnListSyncState,
    entryCount: Int,
    lastSynced: UiText?,
): ListContent {
    val status =
        when {
            entryCount > 0 -> VnListScreenStatus.Content
            lastSynced != null -> VnListScreenStatus.Empty
            syncState.isSyncing || syncState.failure == null -> VnListScreenStatus.FirstSync
            else -> VnListScreenStatus.FirstSyncFailed
        }
    val isContent = status == VnListScreenStatus.Content
    val whyIncomplete = if (syncState.isSyncing) R.string.vnlist_downloading_rest else R.string.vnlist_incomplete
    val failureMessage =
        if (status == VnListScreenStatus.FirstSyncFailed) {
            R.string.vnlist_first_sync_failed_message
        } else {
            R.string.vnlist_incomplete_short
        }
    return ListContent(
        status = status,
        canRefresh = true,
        showLimitedAccess = !session.account.permissions.listRead,
        failure =
            syncState.failure?.let {
                VnListFailureUi(
                    isOffline = it == VnListSyncFailure.Offline,
                    title = UiText.Resource(it.title()),
                    message = lastSynced ?: UiText.Resource(failureMessage),
                )
            },
        count = if (isContent) countText(entryCount) else null,
        detail = if (isContent) lastSynced ?: UiText.Resource(whyIncomplete) else null,
    )
}

private fun countText(entryCount: Int): UiText =
    UiText.Plural(
        R.plurals.vnlist_count,
        quantity = entryCount,
        args = persistentListOf(NumberFormat.getIntegerInstance(Locale.ENGLISH).format(entryCount)),
    )

@StringRes
private fun VnListSyncFailure.title(): Int =
    when (this) {
        VnListSyncFailure.Offline -> R.string.vnlist_failure_offline_title
        VnListSyncFailure.RateLimited -> R.string.vnlist_failure_rate_limited_title
        VnListSyncFailure.Server -> R.string.vnlist_failure_server_title
        VnListSyncFailure.Unexpected -> R.string.vnlist_failure_unexpected_title
    }
