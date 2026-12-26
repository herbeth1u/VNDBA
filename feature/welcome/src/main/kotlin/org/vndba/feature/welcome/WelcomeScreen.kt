package org.vndba.feature.welcome

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.vndba.domain.designsystem.message.MessageEffect
import org.vndba.domain.designsystem.theme.VndbaTheme

/** Text screens cap their content width (`UI-7`). The cap includes the padding. */
private val ContentMaxWidth = 640.dp

/** The size of a layer of an adaptive icon, and the part of it that a launcher shows. */
private val IconLayerSize = 108.dp
private val IconSize = 72.dp

/**
 * The first screen of the app, shown while no choice is stored. It has a Scaffold and no ViewModel (ARCH-STATE-9). The
 * two buttons stay visible while the text scrolls, and they have the same style and the same width: neither choice is
 * put forward.
 */
@Suppress("LongParameterList") // The parameters that the specification of lot LT lists.
@Composable
fun WelcomeScreen(
    uiState: WelcomeUiState,
    @DrawableRes iconBackground: Int,
    @DrawableRes iconForeground: Int,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    MessageEffect(message = uiState.message, snackbarHostState = snackbarHostState, onMessageShown = onMessageShown)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = { ChoiceBar(enabled = uiState.canChoose, onAccept = onAccept, onDecline = onDecline) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = ContentMaxWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppIconImage(iconBackground, iconForeground, Modifier.align(Alignment.CenterHorizontally))
            Presentation()
            ConsentRequest()
            TextButton(onClick = onOpenPrivacyPolicy, contentPadding = PaddingValues(vertical = 8.dp)) {
                Text(stringResource(R.string.welcome_privacy_policy))
            }
        }
    }
}

/** The two layers of the launcher icon, cut to a circle as a launcher does. */
@Composable
private fun AppIconImage(
    @DrawableRes background: Int,
    @DrawableRes foreground: Int,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(IconSize).clip(CircleShape), contentAlignment = Alignment.Center) {
        listOf(background, foreground).forEach { layer ->
            Image(
                painter = painterResource(layer),
                contentDescription = null,
                modifier = Modifier.requiredSize(IconLayerSize),
            )
        }
    }
}

@Composable
private fun Presentation() {
    Text(
        text = stringResource(R.string.welcome_title),
        modifier = Modifier.fillMaxWidth().semantics { heading() },
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineMedium,
    )
    Text(
        text = stringResource(R.string.welcome_subtitle),
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(
            R.string.welcome_feature_offline,
            R.string.welcome_feature_search,
            R.string.welcome_feature_edit,
        ).forEach { Text(text = stringResource(it), style = MaterialTheme.typography.bodyLarge) }
    }
}

@Composable
private fun ConsentRequest() {
    Text(
        text = stringResource(R.string.welcome_consent_title),
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
    )
    listOf(
        R.string.welcome_consent_message,
        R.string.welcome_consent_sent,
        R.string.welcome_consent_never_sent,
        R.string.welcome_consent_recipient,
        R.string.welcome_consent_change,
    ).forEach { Text(text = stringResource(it), style = MaterialTheme.typography.bodyMedium) }
}

@Composable
private fun ChoiceBar(
    enabled: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                    ).wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = ContentMaxWidth)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ChoiceButton(text = stringResource(R.string.welcome_decline), enabled = enabled, onClick = onDecline)
            ChoiceButton(text = stringResource(R.string.welcome_accept), enabled = enabled, onClick = onAccept)
        }
    }
}

/** The label shrinks to fit: with a large font, the word would break in the middle. */
@Composable
private fun RowScope.ChoiceButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val style = MaterialTheme.typography.labelLarge
    FilledTonalButton(onClick = onClick, modifier = Modifier.weight(1f), enabled = enabled) {
        Text(
            text = text,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
            maxLines = 1,
            style = style,
        )
    }
}

@PreviewLightDark
@Composable
private fun WelcomeScreenPreview() = PreviewOf(canChoose = true)

@Preview(device = Devices.PHONE, fontScale = 2f)
@Composable
private fun WelcomeScreenLargeFont() = PreviewOf(canChoose = true)

@Preview(device = Devices.PHONE)
@Composable
private fun WelcomeScreenSaving() = PreviewOf(canChoose = false)

@Composable
private fun PreviewOf(canChoose: Boolean) {
    VndbaTheme(dynamicColor = false) {
        WelcomeScreen(
            uiState = WelcomeUiState(privacyPolicyUrl = "", canChoose = canChoose, message = null),
            iconBackground = android.R.drawable.ic_menu_gallery,
            iconForeground = android.R.drawable.ic_menu_gallery,
            onAccept = {},
            onDecline = {},
            onOpenPrivacyPolicy = {},
            onMessageShown = {},
        )
    }
}
