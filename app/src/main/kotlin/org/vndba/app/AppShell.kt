package org.vndba.app

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.recalculateWindowInsets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import org.vndba.app.navigation.AppNavigator
import org.vndba.app.navigation.TopLevelDestinations
import org.vndba.app.navigation.navigationSuiteLayoutFor
import org.vndba.app.navigation.rememberNavigationState
import org.vndba.app.navigation.toEntries
import org.vndba.core.ui.adaptive.withoutAutoFocus
import org.vndba.domain.web.openCustomTab
import org.vndba.feature.explore.exploreEntries
import org.vndba.feature.login.LoginKey
import org.vndba.feature.login.loginEntries
import org.vndba.feature.preferences.PreferencesKey
import org.vndba.feature.preferences.preferencesEntries
import org.vndba.feature.search.searchEntries
import org.vndba.feature.settings.settingsEntries
import org.vndba.feature.vndetails.VnDetailsKey
import org.vndba.feature.vndetails.vnDetailsEntries
import org.vndba.feature.vnlist.vnListEntries

/**
 * The shell: the four destinations in a `NavigationSuiteScaffold` (a bottom bar below 600 dp, a rail from 600 dp,
 * `ARCH-NAV-8`) around a `NavDisplay` with the Material list-detail scene (`ARCH-NAV-6`). It has no parameter: the
 * navigation state is created here and saved by `rememberSaveable` (`ARCH-STATE-15`).
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun AppShell(modifier: Modifier = Modifier) {
    // ARCH-NAV-15, SEC-12: the address of a link from outside only goes through `deepLinkKey`. The shell exists once
    // the Welcome screen is answered, so the link waits for the answer.
    val activity = LocalActivity.current
    val state = rememberNavigationState(link = activity?.intent?.dataString)
    val navigator = remember(state) { AppNavigator(state) }
    val context = LocalContext.current
    val entryProvider =
        remember(navigator, activity, context) { appEntryProvider(navigator, activity, context) }
    val entries = state.toEntries(entryProvider)

    // Two panes from 600 dp (ARCH-NAV-7) and `PopLatest` (ARCH-NAV-6): the default behaviour never pops a detail.
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val directive = calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth(adaptiveInfo).withoutAutoFocus()
    val listDetailStrategy =
        rememberListDetailSceneStrategy<NavKey>(
            backNavigationBehavior = BackNavigationBehavior.PopLatest,
            directive = directive,
        )

    // The item lambda is not composable, so the labels are resolved here.
    val labels = TopLevelDestinations.map { stringResource(it.label) }

    NavigationSuiteScaffold(
        modifier = modifier,
        // ARCH-NAV-8, UI-2: the width alone decides (the scaffold default also looks at the height).
        layoutType = navigationSuiteLayoutFor(adaptiveInfo.windowSizeClass),
        navigationSuiteItems = {
            TopLevelDestinations.forEachIndexed { index, destination ->
                val label = labels[index]
                item(
                    selected = state.topLevelKey == destination.key,
                    onClick = { navigator.navigate(destination.key) },
                    icon = { Icon(painter = destination.icon.painter(), contentDescription = null) },
                    // UI-10: Material clears the semantics of the icon while the label is shown, so the content
                    // description is set on the item itself.
                    modifier = Modifier.semantics { contentDescription = label },
                    label = { Text(label) },
                )
            }
        },
    ) {
        // UI-11: the scaffold takes the height of its bar, but only consumes the system bar. Without this call, a
        // screen with imePadding counts the bar twice, and a gap appears above the keyboard.
        Box(modifier = Modifier.fillMaxSize().recalculateWindowInsets()) {
            NavDisplay(
                entries = entries,
                onBack = { navigator.goBack() },
                sceneStrategies = listOf(listDetailStrategy),
            )
        }
    }

    // `PopLatest` absorbs the last Back at the base state, so `onBack` never runs there: the Activity finishes here.
    // This handler is declared after `NavDisplay`, so it takes priority when it is enabled (ARCH-NAV-6).
    BackHandler(enabled = state.atBase) { activity?.finish() }
    // Back on the page of a link from outside returns to the app that held the link (ARCH-NAV-15).
    BackHandler(enabled = state.atLink) { activity?.leaveLink() }
}

/** `:app` aggregates the entries; a feature only exposes an extension function (ARCH-NAV-11). */
private fun appEntryProvider(
    navigator: AppNavigator,
    activity: Activity?,
    context: Context,
): (NavKey) -> NavEntry<NavKey> {
    val openLogin = { navigator.navigateOnce(LoginKey) }
    // A link opens the page of the app, or a custom tab when the app has none (ARCH-NAV-15, SEC-12). Every entry that
    // shows links takes this function.
    val openLink: (String) -> Unit = { if (!navigator.openLink(it)) context.openCustomTab(it) }
    return entryProvider {
        vnListEntries(
            onOpenLogin = openLogin,
            onOpenDetails = { navigator.navigateOnce(VnDetailsKey(it)) },
        )
        vnDetailsEntries(
            // The page of a link from outside goes up to My VN list (ARCH-NAV-15).
            onBack = { if (navigator.state.atLink) activity?.openStart() else navigator.goBack() },
            onOpenLogin = openLogin,
            onOpenLink = openLink,
        )
        searchEntries()
        exploreEntries()
        settingsEntries(
            onOpenLogin = openLogin,
            onOpenPreferences = { navigator.navigateOnce(PreferencesKey) },
        )
        loginEntries(onBack = { navigator.goBack() })
        preferencesEntries(onBack = { navigator.goBack() })
    }
}
