package org.vndba.domain.designsystem.message

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * A text that a ViewModel can prepare without a `Context` (`ARCH-STATE-11`, `ARCH-STATE-16`): either a plain string, or
 * a string resource with arguments that are already formatted. Numbers and dates are formatted by the ViewModel or a
 * use case, then passed as strings (`UI-8`). The UI only looks the resource up with [asString].
 */
@Immutable
sealed interface UiText {
    /** A string that is already final, for example a message that comes from the API. */
    data class Plain(
        val value: String,
    ) : UiText

    /** A string resource. Each argument fills one placeholder (`%1$s`, `%2$s`, ...). */
    data class Resource(
        @param:StringRes val id: Int,
        val args: ImmutableList<String> = persistentListOf(),
    ) : UiText

    /** A plurals resource. [quantity] selects the form; [args] fill the placeholders, the count included. */
    data class Plural(
        @param:PluralsRes val id: Int,
        val quantity: Int,
        val args: ImmutableList<String> = persistentListOf(),
    ) : UiText
}

/**
 * Looks the text up in the resources of the current configuration. The spread copies a list of one to three strings,
 * which the vararg of the resource API needs.
 */
@Suppress("SpreadOperator")
@Composable
fun UiText.asString(): String =
    when (this) {
        is UiText.Plain -> value
        is UiText.Resource -> stringResource(id, *args.toTypedArray())
        is UiText.Plural -> pluralStringResource(id, quantity, *args.toTypedArray())
    }
