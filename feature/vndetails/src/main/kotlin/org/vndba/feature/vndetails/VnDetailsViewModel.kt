package org.vndba.feature.vndetails

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.errorReportingExceptionHandler
import org.vndba.core.media.DownloadImageUseCase
import org.vndba.core.media.ShareImageUseCase
import org.vndba.core.network.NetworkException
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.spoilerLevelFor
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Session
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.data.vndetails.model.VnDetails
import org.vndba.data.vndetails.model.VnNotFoundException
import org.vndba.data.vnlist.VnListRepository
import org.vndba.data.vnlist.model.VnLabel
import org.vndba.data.vnlist.model.VnListEntry
import org.vndba.domain.descriptionparser.ParseDescriptionUseCase
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.vndetails.RefreshVnDetailsUseCase
import org.vndba.domain.vndetails.VnDetailsPart
import org.vndba.support.vndbmodel.LabelId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val STOP_TIMEOUT_MS = 5_000L

/** The indicator stays on the screen when `isRefreshing` goes to true and back to false between two frames. */
private val REFRESH_INDICATOR_MIN: Duration = 500.milliseconds

/**
 * The state of the page of one visual novel. The public data and the entry of the user come from two Repositories and
 * are never mixed: the page and the panel are two independent parts of the state.
 */
@Suppress("LongParameterList") // The signature is the contract of lot L8, block 8.
class VnDetailsViewModel(
    private val key: VnDetailsKey,
    private val detailsRepository: VnDetailsRepository,
    private val refreshVnDetails: RefreshVnDetailsUseCase,
    private val parseDescription: ParseDescriptionUseCase,
    vnListRepository: VnListRepository,
    sessionRepository: SessionRepository,
    preferencesRepository: PreferencesRepository,
    private val downloadImage: DownloadImageUseCase,
    private val shareImage: ShareImageUseCase,
    private val errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    private val exceptionHandler =
        errorReportingExceptionHandler(
            errorReporter = errorReporter,
            reportScope = CoroutineScope(viewModelScope.coroutineContext + dispatchers.io),
        )

    private val isMissing = MutableStateFlow(false)
    private val loading = MutableStateFlow(false)
    private val refreshing = MutableStateFlow(false)
    private val failure = MutableStateFlow<DetailsFailure?>(null)
    private val message = MutableStateFlow<VnDetailsMessageUiState?>(null)
    private val sharedImage = MutableStateFlow<String?>(null)

    /** Null until the database has answered. */
    private val stored: StateFlow<StoredDetails?> =
        detailsRepository
            .observeDetails(key.id)
            .map(::keepLast)
            .flowOn(dispatchers.io)
            .stateIn(
                scope = viewModelScope + exceptionHandler,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = null,
            )

    /** Only a preference that changes a text or an image prepares the page again. */
    private val display: Flow<UserPreferences> =
        preferencesRepository.preferences
            .distinctUntilChangedBy { Triple(it.titlesLanguage, it.sexualLevel, it.violenceLevel) }

    private val page: Flow<PageState> =
        combine(stored, display) { stored, preferences ->
            PageState(
                isRead = stored != null,
                content = stored?.details?.let { pageOf(key.id, it, descriptionOf(it), preferences) },
            )
        }

    /** It starts with null, so that a slow read of the list never holds the page back. */
    private val panel: Flow<EntryPanelUi?> =
        combine<Session, VnListEntry?, List<VnLabel>, Boolean, EntryPanelUi?>(
            sessionRepository.session,
            vnListRepository.observeEntry(key.id),
            vnListRepository.observeLabels(),
            vnListRepository.syncState.map { it.lastSyncedAt != null }.distinctUntilChanged(),
            ::panelOf,
        ).onStart { emit(null) }

    /** Only "Spoil me!" shows them: VNDB gives no level to a spoiler of a text (`PREF-5`). */
    private val areSpoilersShown: Flow<Boolean> =
        combine(preferencesRepository.preferences, vnListRepository.observeEntry(key.id)) { preferences, entry ->
            val isFinished = LabelId.BuiltIn.Finished in entry?.labels.orEmpty()
            preferences.spoilerLevelFor(isFinished) == SpoilerLevel.All
        }.onStart { emit(false) }.distinctUntilChanged()

    private val request: Flow<RequestState> = combine(loading, refreshing, failure, isMissing, ::RequestState)

    private val events: Flow<EventState> = combine(message, sharedImage, ::EventState)

    val uiState: StateFlow<VnDetailsUiState> =
        combine(page, areSpoilersShown, panel, request, events) { page, areSpoilersShown, panel, request, events ->
            val status = statusOf(page, request)
            val content = page.content.takeIf { status == VnDetailsStatus.Content }
            VnDetailsUiState(
                status = status,
                isRefreshing = content != null && request.isRefreshing,
                isUpdating = content != null && request.isLoading && !request.isRefreshing,
                failure = request.failure?.toUi(hasCopy = page.content != null),
                images = content?.images ?: persistentListOf(),
                summary = content?.summary,
                areSpoilersShown = areSpoilersShown,
                panel = panel,
                message = events.message,
                sharedImage = events.sharedImage,
            )
        }.flowOn(dispatchers.io)
            .stateIn(
                scope = viewModelScope + exceptionHandler,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = VnDetailsUiState(VnDetailsStatus.Loading),
            )

    init {
        load(isManual = false)
    }

    /** The pull gesture and the "Retry" buttons. Ignored while a request runs. */
    fun onRefresh() = load(isManual = true)

    /** [target] is the document that the user chose. */
    fun onSaveImage(
        url: String,
        target: String,
    ) = export(ifFailed = VnDetailsMessageUiState.SaveFailed) {
        downloadImage(url, target)
        message.update { VnDetailsMessageUiState.ImageSaved(target) }
    }

    fun onShareImage(
        url: String,
        fileName: String,
    ) = export(ifFailed = VnDetailsMessageUiState.ShareFailed) {
        val address = shareImage(url, fileName)
        sharedImage.update { address }
    }

    /** The action of [VnDetailsMessageUiState.ImageSaved] has found no app. */
    fun onOpenImageFailed() = message.update { VnDetailsMessageUiState.OpenFailed }

    /** The share sheet has been asked for. */
    fun onImageShared() = sharedImage.update { null }

    fun onMessageShown() = message.update { null }

    /** A logout and the ceiling of the cache erase the row of a page that is open: the page keeps what it shows. */
    private fun keepLast(details: VnDetails?) = StoredDetails(details ?: stored.value?.details)

    private fun descriptionOf(details: VnDetails) = parseDescription(details.summary.description.orEmpty())

    /** The result arrives through [stored] only. */
    @Suppress("TooGenericExceptionCaught") // Every failure is shown, and the reporter ignores the expected ones.
    private fun load(isManual: Boolean) {
        if (!loading.compareAndSet(expect = false, update = true)) return
        val showsIndicator = isManual && stored.value?.details != null
        refreshing.update { showsIndicator }
        viewModelScope.launch(exceptionHandler + dispatchers.io) {
            val indicator = if (showsIndicator) launch { delay(REFRESH_INDICATOR_MIN) } else null
            try {
                failure.update { null }
                isMissing.update { false }
                refreshVnDetails(key.id, VnDetailsPart.Details, force = isManual)
            } catch (e: CancellationException) {
                throw e
            } catch (_: VnNotFoundException) {
                isMissing.update { true }
            } catch (e: Exception) {
                failure.update { failureOf(e) }
                errorReporter.capture(e)
            } finally {
                withContext(NonCancellable) { indicator?.join() }
                refreshing.update { false }
                loading.update { false }
            }
        }
    }

    @Suppress("TooGenericExceptionCaught") // Every failure is shown, and the reporter ignores the expected ones.
    private fun export(
        ifFailed: VnDetailsMessageUiState,
        block: suspend () -> Unit,
    ) {
        viewModelScope.launch(exceptionHandler + dispatchers.io) {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message.update { ifFailed }
                errorReporter.capture(e)
            }
        }
    }
}

/** An answer of the database: [details] is null without a copy. */
private data class StoredDetails(
    val details: VnDetails?,
)

private class PageState(
    val isRead: Boolean,
    val content: PageContent?,
)

private class RequestState(
    val isLoading: Boolean,
    val isRefreshing: Boolean,
    val failure: DetailsFailure?,
    val isMissing: Boolean,
)

private class EventState(
    val message: VnDetailsMessageUiState?,
    val sharedImage: String?,
)

private enum class DetailsFailure(
    @param:StringRes val titleId: Int,
) {
    Offline(R.string.vndetails_offline_title),
    RateLimited(R.string.vndetails_rate_limited_title),
    Server(R.string.vndetails_server_title),
    Unexpected(R.string.vndetails_unexpected_title),
}

private fun failureOf(exception: Exception): DetailsFailure =
    when (exception) {
        is NetworkException.Offline -> DetailsFailure.Offline
        is NetworkException.RateLimited -> DetailsFailure.RateLimited
        is NetworkException.Server -> DetailsFailure.Server
        else -> DetailsFailure.Unexpected
    }

private fun DetailsFailure.toUi(hasCopy: Boolean): VnDetailsFailureUi {
    val isOffline = this == DetailsFailure.Offline
    val messageId =
        when {
            hasCopy -> R.string.vndetails_outdated_message
            isOffline -> R.string.vndetails_offline_message
            else -> R.string.vndetails_failed_message
        }
    return VnDetailsFailureUi(isOffline, title = UiText.Resource(titleId), message = UiText.Resource(messageId))
}

/** A failure waits for the database: the error never flashes before a copy that is about to be read. */
private fun statusOf(
    page: PageState,
    request: RequestState,
): VnDetailsStatus =
    when {
        request.isMissing -> VnDetailsStatus.NotFound
        page.content != null -> VnDetailsStatus.Content
        request.failure != null && page.isRead -> VnDetailsStatus.Failed
        else -> VnDetailsStatus.Loading
    }
