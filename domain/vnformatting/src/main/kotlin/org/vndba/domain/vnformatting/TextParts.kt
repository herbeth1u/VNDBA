package org.vndba.domain.vnformatting

import androidx.annotation.StringRes
import kotlinx.collections.immutable.persistentListOf
import org.vndba.domain.designsystem.message.UiText

/** [parts] separated by " • ". Null when it is empty. */
fun dotted(parts: List<UiText>): UiText? = parts.joined(R.string.vnformatting_dot_pair)

/** [parts] separated by ", ". Null when it is empty. */
fun listed(parts: List<UiText>): UiText? = parts.joined(R.string.vnformatting_comma_pair)

/** From the left: the first two parts, then the result and the third one. */
private fun List<UiText>.joined(
    @StringRes pairId: Int,
): UiText? = reduceOrNull { start, part -> UiText.Composed(pairId, persistentListOf(start, part)) }
