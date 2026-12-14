package org.vndba.domain.designsystem

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The one trivial composable of the skeleton. The theme and the components arrive with lot L1. */
@Composable
fun SkeletonText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text = text, modifier = modifier)
}
