package org.vndba.domain.designsystem.loading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.preview.PreviewSurface

/**
 * A linear loading bar across the width it is given. It is determinate when [progress] is set (a value from 0 to 1,
 * read lazily so that a change redraws only the bar), otherwise indeterminate.
 *
 * Where it goes is the screen's choice: under the top bar when there is one, at the top of the screen when there is
 * not (`UI-9`).
 */
@Composable
fun LoadingBar(
    modifier: Modifier = Modifier,
    progress: (() -> Float)? = null,
) {
    val barModifier = modifier.fillMaxWidth()
    if (progress == null) {
        LinearProgressIndicator(modifier = barModifier)
    } else {
        LinearProgressIndicator(progress = progress, modifier = barModifier)
    }
}

@PreviewLightDark
@Composable
private fun LoadingBarPreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            LoadingBar()
            LoadingBar(progress = { 0.6f })
        }
    }
}
