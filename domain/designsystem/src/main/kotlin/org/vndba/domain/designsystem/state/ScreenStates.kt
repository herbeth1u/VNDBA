package org.vndba.domain.designsystem.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.preview.PreviewSurface

/** Text screens cap their content width (`UI-7`). The cap includes the padding. */
private val StateMaxWidth = 640.dp

/**
 * A screen or a pane with nothing to show. The texts are prepared by the caller (`ARCH-STATE-11`). The component fills
 * the space it is given and does not handle insets: the screen that hosts it does (`UI-1`).
 */
@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: AppIcon? = null,
    action: StateAction? = null,
) {
    StateContent(
        title = title,
        message = message,
        icon = icon,
        action = action,
        modifier = modifier,
    )
}

/** A failure the user can read about and, when [action] is set, retry. */
@Composable
fun ErrorState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    action: StateAction? = null,
) {
    StateContent(
        title = title,
        message = message,
        icon = AppIcon.Error,
        action = action,
        modifier = modifier,
    )
}

/** What a screen shows when it has no cached copy and the network is unreachable. */
@Composable
fun OfflineState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    action: StateAction? = null,
) {
    StateContent(
        title = title,
        message = message,
        icon = AppIcon.Offline,
        action = action,
        modifier = modifier,
    )
}

@Composable
private fun StateContent(
    title: String,
    message: String?,
    icon: AppIcon?,
    action: StateAction?,
    modifier: Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier =
                Modifier
                    .widthIn(max = StateMaxWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                val tint =
                    if (icon == AppIcon.Error) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                // Decorative: the title says the same thing.
                Icon(
                    painter = icon.painter(),
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = tint,
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            if (message != null) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (action != null) {
                Spacer(Modifier.height(8.dp))
                Button(onClick = action.onClick) { Text(action.label) }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun EmptyStatePreview() {
    PreviewSurface {
        EmptyState(
            title = "Nothing here yet",
            message = "Visual novels you add to your lists appear here.",
            icon = AppIcon.MyVnList,
        )
    }
}

@PreviewLightDark
@Composable
private fun ErrorStatePreview() {
    PreviewSurface {
        ErrorState(
            title = "Something went wrong",
            message = "The list could not be loaded.",
            action = StateAction(label = "Try again", onClick = {}),
        )
    }
}

@PreviewLightDark
@Composable
private fun OfflineStatePreview() {
    PreviewSurface {
        OfflineState(
            title = "You are offline",
            message = "Connect to the internet to load this screen.",
            action = StateAction(label = "Try again", onClick = {}),
        )
    }
}
