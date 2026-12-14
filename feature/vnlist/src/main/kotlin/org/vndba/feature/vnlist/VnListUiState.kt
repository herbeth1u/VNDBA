package org.vndba.feature.vnlist

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/** What the Screen shows (ARCH-STATE-7): immutable, `val` only, immutable collections. */
data class VnListUiState(
    val heading: String,
    val titles: ImmutableList<String> = persistentListOf(),
    val sortDescending: Boolean = false,
)
