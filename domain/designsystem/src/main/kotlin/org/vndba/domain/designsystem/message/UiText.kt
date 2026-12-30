package org.vndba.domain.designsystem.message

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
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

    /** A string resource whose placeholders are filled by other texts, each looked up in its turn. */
    data class Composed(
        @param:StringRes val id: Int,
        val args: ImmutableList<UiText>,
    ) : UiText

    /** The [parts], one after the other and with nothing between them. */
    data class Joined(
        val parts: ImmutableList<UiText>,
    ) : UiText
}

/** Looks the text up in the resources of the current configuration. */
@Composable
@ReadOnlyComposable
fun UiText.asString(): String = asString(LocalResources.current)

/**
 * The same outside a composition, for example in a callback that needs one text of a long list. The spread copies a
 * list of one to three strings, which the vararg of the resource API needs.
 */
@Suppress("SpreadOperator")
fun UiText.asString(resources: Resources): String =
    when (this) {
        is UiText.Plain -> value
        is UiText.Resource -> resources.getString(id, *args.toTypedArray())
        is UiText.Plural -> resources.getQuantityString(id, quantity, *args.toTypedArray())
        is UiText.Composed -> resources.getString(id, *args.map { it.asString(resources) }.toTypedArray())
        is UiText.Joined -> parts.joinToString(separator = "") { it.asString(resources) }
    }
