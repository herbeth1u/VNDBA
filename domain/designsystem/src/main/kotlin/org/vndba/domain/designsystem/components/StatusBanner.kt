package org.vndba.domain.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.preview.PreviewSurface
import org.vndba.domain.designsystem.state.StateAction

/** The banner caps its width, as the text screens do (`UI-7`). */
private val BannerMaxWidth = 640.dp

/**
 * A `TextButton` keeps space around its label: 12 dp at the sides, and 14 dp above and below with its touch target of
 * 48 dp. With this padding, the label is 16 dp from the edges of the card.
 */
private val ActionPadding = PaddingValues(start = 4.dp, end = 4.dp, bottom = 2.dp)

enum class StatusBannerTone { Info, Error }

/**
 * A persistent message above the content of a screen. The texts are prepared by the caller (`ARCH-STATE-11`). It takes
 * the width it is given, and the card inside is centred and at most 640 dp wide.
 */
@Suppress("LongParameterList") // The signature is the contract of lot L5: every optional parameter has a default.
@Composable
fun StatusBanner(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    tone: StatusBannerTone = StatusBannerTone.Info,
    icon: AppIcon? = null,
    action: StateAction? = null,
) {
    val bottomPadding = if (action == null) 16.dp else 0.dp
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Card(
            modifier = Modifier.widthIn(max = BannerMaxWidth).fillMaxWidth(),
            colors = tone.cardColors(),
        ) {
            Row(
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = bottomPadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (icon != null) {
                    // Decorative: the title says the same thing.
                    Icon(painter = icon.painter(), contentDescription = null, modifier = Modifier.size(24.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = title, style = MaterialTheme.typography.titleSmall)
                    Text(text = message, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (action != null) {
                TextButton(
                    onClick = action.onClick,
                    modifier = Modifier.align(Alignment.End).padding(ActionPadding),
                    colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current),
                ) {
                    Text(action.label)
                }
            }
        }
    }
}

@Composable
private fun StatusBannerTone.cardColors(): CardColors =
    when (this) {
        StatusBannerTone.Info -> {
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }

        StatusBannerTone.Error -> {
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }

@PreviewLightDark
@Composable
private fun StatusBannerInfoPreview() {
    PreviewSurface {
        StatusBanner(
            title = "Limited access",
            message = "Only the public part of your list is shown.",
            modifier = Modifier.padding(16.dp),
            icon = AppIcon.Info,
            action = StateAction(label = "Manage", onClick = {}),
        )
    }
}

@PreviewLightDark
@Composable
private fun StatusBannerErrorPreview() {
    PreviewSurface {
        StatusBanner(
            title = "No connection",
            message = "The list was not updated.",
            modifier = Modifier.padding(16.dp),
            tone = StatusBannerTone.Error,
            icon = AppIcon.Offline,
            action = StateAction(label = "Try again", onClick = {}),
        )
    }
}
