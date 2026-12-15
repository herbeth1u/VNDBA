package org.vndba.domain.designsystem.state

import androidx.compose.runtime.Immutable

/** The optional action of a state: a label that the caller already resolved, and what a tap does. */
@Immutable
data class StateAction(
    val label: String,
    val onClick: () -> Unit,
)
