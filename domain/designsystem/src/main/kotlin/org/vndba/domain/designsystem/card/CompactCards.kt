package org.vndba.domain.designsystem.card

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Below this width of a column of cards, multiplied by the font scale, the cards are compact. */
private val COMPACT_LIST_WIDTH = 310.dp

/** Whether the cards of a column of this [width] are compact. */
@Composable
fun areCardsCompact(width: Dp): Boolean = width < COMPACT_LIST_WIDTH * LocalDensity.current.fontScale
