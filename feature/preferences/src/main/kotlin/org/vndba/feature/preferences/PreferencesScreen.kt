@file:Suppress("TooManyFunctions") // One function per section of the screen, and its four previews.

package org.vndba.feature.preferences

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import org.vndba.core.ui.components.LoadingBar
import org.vndba.domain.designsystem.components.AppTopBar
import org.vndba.domain.designsystem.message.MessageEffect
import org.vndba.domain.designsystem.state.ReadFailedBanner
import org.vndba.domain.designsystem.state.ReadFailedState
import org.vndba.domain.designsystem.theme.VndbaTheme

/** Text screens cap their content width (`UI-7`). The cap includes the padding. */
private val ContentMaxWidth = 640.dp

/**
 * The Preferences screen. It has a Scaffold and no ViewModel (ARCH-STATE-9); the Scaffold applies the insets (UI-1).
 * Every change is saved at once, so there is no Save button. The labels of a control are in the order of the entries of
 * its enum.
 */
@Suppress("LongParameterList") // The parameters that the specifications of the lots L6, LT and LP list.
@Composable
fun PreferencesScreen(
    uiState: PreferencesUiState,
    dynamicColorsAvailable: Boolean,
    appLinkSettingsAvailable: Boolean,
    onRetry: () -> Unit,
    onChange: (PreferenceChange) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenAppLinkSettings: () -> Unit,
    onMessageShown: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    MessageEffect(message = uiState.message, snackbarHostState = snackbarHostState, onMessageShown = onMessageShown)
    var openSheet by rememberSaveable { mutableStateOf<ReleaseSheet?>(null) }
    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            topBar = { AppTopBar(title = stringResource(R.string.preferences_title), onBack = onBack) },
        ) { innerPadding ->
            if (uiState.choices == null && uiState.hasReadFailed) {
                ReadFailedState(onRetry = onRetry, modifier = Modifier.padding(innerPadding))
            } else if (uiState.choices == null) {
                LoadingBar(modifier = Modifier.padding(innerPadding))
            } else {
                PreferencesContent(
                    choices = uiState.choices,
                    hasReadFailed = uiState.hasReadFailed,
                    dynamicColorsAvailable = dynamicColorsAvailable,
                    appLinkSettingsAvailable = appLinkSettingsAvailable,
                    onRetry = onRetry,
                    onChange = onChange,
                    onOpenSheet = { openSheet = it },
                    onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                    onOpenAppLinkSettings = onOpenAppLinkSettings,
                    innerPadding = innerPadding,
                )
            }
        }
        if (uiState.choices != null) {
            ReleaseSheets(
                choices = uiState.choices,
                openSheet = openSheet,
                onChange = onChange,
                onDismiss = { openSheet = null },
            )
        }
        // Above the sheets, which would hide the message of a change that was not saved.
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}

@Suppress("LongParameterList") // The parameters of the screen that its content needs.
@Composable
private fun PreferencesContent(
    choices: PreferencesChoices,
    hasReadFailed: Boolean,
    dynamicColorsAvailable: Boolean,
    appLinkSettingsAvailable: Boolean,
    onRetry: () -> Unit,
    onChange: (PreferenceChange) -> Unit,
    onOpenSheet: (ReleaseSheet) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenAppLinkSettings: () -> Unit,
    innerPadding: PaddingValues,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = ContentMaxWidth)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
    ) {
        if (hasReadFailed) ReadFailedBanner(onRetry, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        AppearanceSection(choices = choices, dynamicColorsAvailable = dynamicColorsAvailable, onChange = onChange)
        TitlesSection(choices = choices, onChange = onChange)
        SpoilersSection(choices = choices, onChange = onChange)
        ImagesSection(choices = choices, onChange = onChange)
        ReleasesSection(choices = choices, onOpenSheet = onOpenSheet)
        ListSection(choices = choices, onChange = onChange)
        if (appLinkSettingsAvailable) LinksSection(onOpenAppLinkSettings = onOpenAppLinkSettings)
        PrivacySection(choices = choices, onChange = onChange, onOpenPrivacyPolicy = onOpenPrivacyPolicy)
    }
}

@Composable
private fun AppearanceSection(
    choices: PreferencesChoices,
    dynamicColorsAvailable: Boolean,
    onChange: (PreferenceChange) -> Unit,
) {
    PreferenceSection(stringResource(R.string.preferences_section_appearance))
    ChoicePreference(
        title = stringResource(R.string.preferences_theme),
        labels =
            persistentListOf(
                stringResource(R.string.preferences_theme_system),
                stringResource(R.string.preferences_theme_light),
                stringResource(R.string.preferences_theme_dark),
            ),
        selectedIndex = choices.themeMode.ordinal,
        onSelect = { onChange(PreferenceChange.Theme(ThemeOption.entries[it])) },
    )
    if (dynamicColorsAvailable) {
        SwitchPreference(
            title = stringResource(R.string.preferences_dynamic_colors),
            description = stringResource(R.string.preferences_dynamic_colors_description),
            checked = choices.dynamicColors,
            onCheckedChange = { onChange(PreferenceChange.DynamicColors(it)) },
        )
    }
}

@Composable
private fun TitlesSection(
    choices: PreferencesChoices,
    onChange: (PreferenceChange) -> Unit,
) {
    PreferenceSection(stringResource(R.string.preferences_section_titles))
    ChoicePreference(
        title = stringResource(R.string.preferences_titles_language),
        labels =
            persistentListOf(
                stringResource(R.string.preferences_titles_romanized),
                stringResource(R.string.preferences_titles_original),
            ),
        selectedIndex = choices.titlesLanguage.ordinal,
        onSelect = { onChange(PreferenceChange.Titles(TitlesOption.entries[it])) },
    )
}

@Composable
private fun SpoilersSection(
    choices: PreferencesChoices,
    onChange: (PreferenceChange) -> Unit,
) {
    PreferenceSection(stringResource(R.string.preferences_section_spoilers))
    LevelPreference(
        title = stringResource(R.string.preferences_spoiler_level),
        labels =
            persistentListOf(
                stringResource(R.string.preferences_spoiler_hide),
                stringResource(R.string.preferences_spoiler_minor),
                stringResource(R.string.preferences_spoiler_all),
            ),
        selectedIndex = choices.spoilerLevel.ordinal,
        onSelect = { onChange(PreferenceChange.Spoilers(SpoilerOption.entries[it])) },
    )
    SwitchPreference(
        title = stringResource(R.string.preferences_spoil_if_finished),
        description = stringResource(R.string.preferences_spoil_if_finished_description),
        checked = choices.spoilIfFinished,
        onCheckedChange = { onChange(PreferenceChange.SpoilIfFinished(it)) },
    )
}

@Composable
private fun ImagesSection(
    choices: PreferencesChoices,
    onChange: (PreferenceChange) -> Unit,
) {
    PreferenceSection(stringResource(R.string.preferences_section_images))
    Text(
        text = stringResource(R.string.preferences_images_description),
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
    LevelPreference(
        title = stringResource(R.string.preferences_sexual_level),
        labels =
            persistentListOf(
                stringResource(R.string.preferences_sexual_safe),
                stringResource(R.string.preferences_sexual_suggestive),
                stringResource(R.string.preferences_sexual_explicit),
            ),
        selectedIndex = choices.sexualLevel.ordinal,
        onSelect = { onChange(PreferenceChange.Sexual(SexualOption.entries[it])) },
    )
    LevelPreference(
        title = stringResource(R.string.preferences_violence_level),
        labels =
            persistentListOf(
                stringResource(R.string.preferences_violence_safe),
                stringResource(R.string.preferences_violence_violent),
                stringResource(R.string.preferences_violence_brutal),
            ),
        selectedIndex = choices.violenceLevel.ordinal,
        onSelect = { onChange(PreferenceChange.Violence(ViolenceOption.entries[it])) },
    )
}

@Composable
private fun ListSection(
    choices: PreferencesChoices,
    onChange: (PreferenceChange) -> Unit,
) {
    PreferenceSection(stringResource(R.string.preferences_section_list))
    SwitchPreference(
        title = stringResource(R.string.preferences_reset_filters),
        description = stringResource(R.string.preferences_reset_filters_description),
        checked = choices.resetFiltersAtStartup,
        onCheckedChange = { onChange(PreferenceChange.ResetFilters(it)) },
    )
}

/** The row stores nothing and shows no state: only the system knows which links the user allows. */
@Composable
private fun LinksSection(onOpenAppLinkSettings: () -> Unit) {
    PreferenceSection(stringResource(R.string.preferences_section_links))
    LinkPreference(
        title = stringResource(R.string.preferences_vndb_links),
        description = stringResource(R.string.preferences_vndb_links_description),
        onClick = onOpenAppLinkSettings,
    )
}

@Composable
private fun PrivacySection(
    choices: PreferencesChoices,
    onChange: (PreferenceChange) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
) {
    PreferenceSection(stringResource(R.string.preferences_section_privacy))
    SwitchPreference(
        title = stringResource(R.string.preferences_crash_reports),
        description = stringResource(R.string.preferences_crash_reports_description),
        checked = choices.sendCrashReports,
        onCheckedChange = { onChange(PreferenceChange.CrashReports(it)) },
    )
    LinkPreference(
        title = stringResource(R.string.preferences_privacy_policy),
        description = stringResource(R.string.preferences_privacy_policy_description),
        onClick = onOpenPrivacyPolicy,
    )
}

private val PreviewChoices =
    PreferencesChoices(
        themeMode = ThemeOption.System,
        dynamicColors = true,
        titlesLanguage = TitlesOption.Romanized,
        spoilerLevel = SpoilerOption.Hide,
        spoilIfFinished = false,
        sexualLevel = SexualOption.Safe,
        violenceLevel = ViolenceOption.Safe,
        releaseLanguages = PreviewLanguages,
        releasePlatforms = PreviewPlatforms,
        resetFiltersAtStartup = false,
        sendCrashReports = false,
    )

@PreviewLightDark
@Composable
private fun PreferencesScreenDefaults() = PreviewOf(PreviewChoices)

@PreviewLightDark
@Composable
private fun PreferencesScreenWithoutDynamicColors() =
    PreviewOf(PreviewChoices, dynamicColorsAvailable = false, appLinkSettingsAvailable = false)

@PreviewLightDark
@Composable
private fun PreferencesScreenLoading() = PreviewOf(choices = null)

@PreviewLightDark
@Composable
private fun PreferencesScreenReadFailed() = PreviewOf(choices = null, hasReadFailed = true)

@PreviewLightDark
@Composable
private fun PreferencesScreenReadFailedWithChoices() = PreviewOf(PreviewChoices, hasReadFailed = true)

@Preview(fontScale = 2f, widthDp = 360, heightDp = 2200)
@Composable
private fun PreferencesScreenLargeFont() =
    PreviewOf(
        PreferencesChoices(
            themeMode = ThemeOption.Dark,
            dynamicColors = true,
            titlesLanguage = TitlesOption.Original,
            spoilerLevel = SpoilerOption.All,
            spoilIfFinished = true,
            sexualLevel = SexualOption.Explicit,
            violenceLevel = ViolenceOption.Brutal,
            releaseLanguages = PreviewLanguages,
            releasePlatforms = PreviewPlatforms,
            resetFiltersAtStartup = true,
            sendCrashReports = true,
        ),
    )

@Composable
private fun PreviewOf(
    choices: PreferencesChoices?,
    dynamicColorsAvailable: Boolean = true,
    appLinkSettingsAvailable: Boolean = true,
    hasReadFailed: Boolean = false,
) {
    VndbaTheme(dynamicColor = false) {
        PreferencesScreen(
            uiState = PreferencesUiState(choices, privacyPolicyUrl = "", message = null, hasReadFailed),
            dynamicColorsAvailable = dynamicColorsAvailable,
            appLinkSettingsAvailable = appLinkSettingsAvailable,
            onRetry = {},
            onChange = {},
            onOpenPrivacyPolicy = {},
            onOpenAppLinkSettings = {},
            onMessageShown = {},
            onBack = {},
        )
    }
}
