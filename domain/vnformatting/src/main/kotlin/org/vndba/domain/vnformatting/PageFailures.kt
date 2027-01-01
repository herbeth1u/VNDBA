package org.vndba.domain.vnformatting

import androidx.annotation.StringRes
import org.vndba.core.network.NetworkException
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.page.PageFailureUi

private enum class PageFailure(
    @param:StringRes val titleId: Int,
) {
    Offline(R.string.vnformatting_offline_title),
    RateLimited(R.string.vnformatting_rate_limited_title),
    Server(R.string.vnformatting_server_title),
    Unexpected(R.string.vnformatting_unexpected_title),
}

/** The page that fails: each one has its own texts for what the device does not hold. */
enum class FailedPage(
    @param:StringRes internal val offlineId: Int,
    @param:StringRes internal val failedId: Int,
) {
    VisualNovel(R.string.vnformatting_vn_offline_message, R.string.vnformatting_vn_failed_message),
    Character(R.string.vnformatting_character_offline_message, R.string.vnformatting_character_failed_message),
    Release(R.string.vnformatting_release_offline_message, R.string.vnformatting_release_failed_message),
}

/** What a [page] says when its request has failed. With [hasCopy], it shows what the device holds. */
fun pageFailureUi(
    exception: Exception,
    page: FailedPage,
    hasCopy: Boolean,
): PageFailureUi {
    val failure = failureOf(exception)
    val isOffline = failure == PageFailure.Offline
    val messageId =
        when {
            hasCopy -> R.string.vnformatting_outdated_message
            isOffline -> page.offlineId
            else -> page.failedId
        }
    return PageFailureUi(
        isOffline = isOffline,
        title = UiText.Resource(failure.titleId),
        message = UiText.Resource(messageId),
    )
}

private fun failureOf(exception: Exception): PageFailure =
    when (exception) {
        is NetworkException.Offline -> PageFailure.Offline
        is NetworkException.RateLimited -> PageFailure.RateLimited
        is NetworkException.Server -> PageFailure.Server
        else -> PageFailure.Unexpected
    }
