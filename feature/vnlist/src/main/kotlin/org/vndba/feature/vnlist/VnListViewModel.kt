package org.vndba.feature.vnlist

import androidx.annotation.StringRes
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import org.vndba.core.common.formatTimeOrDateTime
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.errorReportingExceptionHandler
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Session
import org.vndba.data.vnlist.VnListCriteriaRepository
import org.vndba.data.vnlist.VnListRepository
import org.vndba.data.vnlist.model.VnListCriteria
import org.vndba.data.vnlist.model.VnListSyncFailure
import org.vndba.data.vnlist.model.VnListSyncState
import org.vndba.data.vnlist.model.VnListSyncTrigger
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.vnlist.SyncVnListUseCase
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val STOP_TIMEOUT_MS = 5_000L

/** The indicator stays on the screen when `isRefreshing` goes to true and back to false between two frames. */
private val REFRESH_INDICATOR_MIN: Duration = 500.milliseconds

/**
 * The state of My VN list: the session, the synchronisation, and the local entries sorted and filtered on the device.
 * Each flow adds one step, so that a change of the sort or of the text does not prepare the cards again.
 */
@Suppress("LongParameterList") // The signature is the contract of lot L7.
class VnListViewModel(
    sessionRepository: SessionRepository,
    vnListRepository: VnListRepository,
    private val criteriaRepository: VnListCriteriaRepository,
    preferencesRepository: PreferencesRepository,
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

    /** The text of the field (`ARCH-STATE-3`, `ARCH-STATE-4`). Empty at each start of the process. */
    val query: StateFlow<TextFieldState> = MutableStateFlow(TextFieldState()).asStateFlow()

    /** Its waiters are served in the order of their calls. */
    private val writes = Mutex()

    private val refreshing = MutableStateFlow(false)

    /** No debounce: the filter works on cards that are already in memory (ADR 0033). */
    private val typedText: Flow<String> = snapshotFlow { query.value.text.toString() }

    /** Only a preference that changes a card prepares the cards again. */
    private val display: Flow<UserPreferences> =
        preferencesRepository.preferences
            .distinctUntilChangedBy { Triple(it.titlesLanguage, it.sexualLevel, it.violenceLevel) }

    private val prepared: Flow<PreparedList> =
        combine(vnListRepository.observeCards(), vnListRepository.observeLabels(), display, ::prepareList)

    private val sorted: Flow<SortedList> = combine(prepared, criteriaRepository.criteria, ::sortList)

    private val shown: Flow<ShownList> = combine(sorted, typedText, ::showList)

    /** The texts are prepared here, not in [uiState]: a change of [refreshing] does not prepare them again. */
    private val content: Flow<ListContent> =
        combine(sessionRepository.session, vnListRepository.syncState, shown) { session, syncState, shown ->
            when (session) {
                Session.NotConnected -> {
                    ListContent(VnListScreenStatus.NotConnected)
                }

                is Session.Expired -> {
                    expiredContent(shown)
                }

                is Session.Connected -> {
                    connectedContent(session, syncState, shown, syncState.lastSyncedAt?.let(::lastSynced))
                }
            }
        }

    val uiState: StateFlow<VnListUiState> =
        combine(content, refreshing, remoteConfigRepository.config) { content, isRefreshing, config ->
            VnListUiState(
                status = content.status,
                canRefresh = content.canRefresh,
                isRefreshing = isRefreshing && content.canRefresh,
                showTokenRejected = content.showTokenRejected,
                showLimitedAccess = content.showLimitedAccess,
                failure = content.failure,
                incomplete = content.incomplete,
                cards = content.list?.cards ?: persistentListOf(),
                indexLabels = content.indexLabels,
                selectionKey = content.list?.selectionKey.orEmpty(),
                panel = content.list?.panel,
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

    fun onPanelAction(action: VnListPanelAction) = store { it.after(action) }

    /** The button of the empty result: clears the text and the filters, keeps the sort. Called on the main thread. */
    fun onClearTextAndFilters() {
        query.value.clearText()
        store { it.withoutFilters() }
    }

    /**
     * The lock is asked on the main dispatcher, so fast taps are stored in their order (an exception to
     * `ARCH-STATE-18`, ADR 0031). A write that has started ends, even when the screen is closed. A failure is reported
     * by the handler, and the panel keeps the stored choice.
     */
    private fun store(transform: (VnListCriteria) -> VnListCriteria) {
        viewModelScope.launch(exceptionHandler) {
            writes.withLock {
                withContext(NonCancellable + dispatchers.io) { criteriaRepository.update(transform) }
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
@Suppress("LongParameterList") // One property per part of the screen, each with a default value.
private class ListContent(
    val status: VnListScreenStatus,
    val canRefresh: Boolean = false,
    val showTokenRejected: Boolean = false,
    val showLimitedAccess: Boolean = false,
    val failure: VnListFailureUi? = null,
    val incomplete: UiText? = null,
    /** Not null exactly when [status] is `Content`. */
    val list: ShownList? = null,
) {
    /** The banners and the line of an incomplete list are items of the list too. */
    val indexLabels: ImmutableList<String> =
        indexLabels(
            cardLabels = list?.labels.orEmpty(),
            leadingItems =
                listOf(
                    showTokenRejected,
                    showLimitedAccess,
                    failure != null,
                    incomplete != null,
                ).count { it },
        )
}

/**
 * The local list stays readable under one banner. A request would fail with the rejected token, so no other is shown.
 */
private fun expiredContent(shown: ShownList): ListContent =
    if (shown.total == 0) {
        ListContent(VnListScreenStatus.TokenRejected)
    } else {
        ListContent(VnListScreenStatus.Content, showTokenRejected = true, list = shown)
    }

/** [lastSynced] is null while the local list is incomplete, which is never shown as complete (`L5-I20`). */
private fun connectedContent(
    session: Session.Connected,
    syncState: VnListSyncState,
    shown: ShownList,
    lastSynced: UiText?,
): ListContent {
    val status =
        when {
            shown.total > 0 -> VnListScreenStatus.Content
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
        incomplete = if (isContent && lastSynced == null) UiText.Resource(whyIncomplete) else null,
        list = shown.takeIf { isContent },
    )
}

@StringRes
private fun VnListSyncFailure.title(): Int =
    when (this) {
        VnListSyncFailure.Offline -> R.string.vnlist_failure_offline_title
        VnListSyncFailure.RateLimited -> R.string.vnlist_failure_rate_limited_title
        VnListSyncFailure.Server -> R.string.vnlist_failure_server_title
        VnListSyncFailure.Unexpected -> R.string.vnlist_failure_unexpected_title
    }
