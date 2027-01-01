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

/** What a page says when its request has failed. With [hasCopy], the page shows what the device holds. */
fun pageFailureUi(
    exception: Exception,
    hasCopy: Boolean,
): PageFailureUi {
    val failure = failureOf(exception)
    val isOffline = failure == PageFailure.Offline
    val messageId =
        when {
            hasCopy -> R.string.vnformatting_outdated_message
            isOffline -> R.string.vnformatting_offline_message
            else -> R.string.vnformatting_failed_message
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
