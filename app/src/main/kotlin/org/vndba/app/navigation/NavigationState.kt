package org.vndba.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

/**
 * The navigation state: the start destination, the current top-level destination and one back stack per top-level
 * destination (ARCH-NAV-1, ARCH-NAV-3).
 *
 * It is 100 % UI state (ARCH-STATE-15): `mutableStateOf` saved with `rememberSaveable`, and no ViewModel. A back stack
 * is a plain `MutableList` here so that the state and [AppNavigator] are tested on the JVM; in the app each one is the
 * `NavBackStack` that `rememberNavBackStack` saves across a rotation and a process death (ARCH-NAV-13).
 */
@Stable
class NavigationState(
    val startKey: NavKey,
    currentTopLevelKey: MutableState<NavKey>,
    val backStacks: Map<NavKey, MutableList<NavKey>>,
    val isFromLink: Boolean = false,
) {
    var topLevelKey: NavKey by currentTopLevelKey

    /**
     * The stacks whose entries are displayed, in display order (the last one is on top). The start stack is always
     * displayed, so that Back leaves the app through the start destination (ARCH-NAV-3).
     */
    val stacksInUse: List<NavKey>
        get() = if (topLevelKey == startKey) listOf(startKey) else listOf(startKey, topLevelKey)

    /** `atBase` of ARCH-NAV-6: the start destination with a stack of one entry. */
    val atBase: Boolean
        get() = topLevelKey == startKey && backStacks.getValue(startKey).size == 1

    /**
     * The page of a link from outside is on top of the start destination (ARCH-NAV-15). The details are stacked
     * (ARCH-NAV-5), so the size of the stack is enough.
     */
    val atLink: Boolean
        get() = isFromLink && topLevelKey == startKey && backStacks.getValue(startKey).size == 2
}

/**
 * The top-level destinations, saved by their position in [TopLevelKeys] (a key itself is not saved here).
 *
 * [link] is the address of a link from outside. Its page, when the app has one, starts on top of the start destination.
 * A recreated Activity restores its stacks, so the link is not opened again. The address is the parameter, and not its
 * key, because a `NavKey` is not stable (ARCH-STATE-12).
 */
@Composable
fun rememberNavigationState(link: String?): NavigationState {
    val linkKey = remember { link?.let(::deepLinkKey) }
    val currentTopLevelKey =
        rememberSaveable(
            saver =
                Saver<MutableState<NavKey>, Int>(
                    save = { TopLevelKeys.indexOf(it.value) },
                    restore = { mutableStateOf(TopLevelKeys[it]) },
                ),
        ) { mutableStateOf(StartKey) }
    // `rememberNavBackStack` serializes the keys, which therefore are `@Serializable` (ARCH-NAV-1).
    val backStacks: Map<NavKey, MutableList<NavKey>> =
        TopLevelKeys.associateWith { key ->
            if (key == StartKey && linkKey != null) rememberNavBackStack(key, linkKey) else rememberNavBackStack(key)
        }
    val isFromLink = rememberSaveable { linkKey != null }
    return remember { NavigationState(StartKey, currentTopLevelKey, backStacks, isFromLink) }
}

/**
 * The entries of every displayed stack, each stack with its own decorators (ARCH-NAV-4): with one shared list, the
 * ViewModels of a tab that is not shown would be cleared.
 */
@Composable
fun NavigationState.toEntries(entryProvider: (NavKey) -> NavEntry<NavKey>): List<NavEntry<NavKey>> {
    val decorated =
        backStacks.mapValues { (_, stack) ->
            rememberDecoratedNavEntries(
                backStack = stack,
                entryDecorators =
                    listOf(
                        rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
                        rememberViewModelStoreNavEntryDecorator<NavKey>(),
                    ),
                entryProvider = entryProvider,
            )
        }
    return stacksInUse.flatMap { decorated.getValue(it) }
}
