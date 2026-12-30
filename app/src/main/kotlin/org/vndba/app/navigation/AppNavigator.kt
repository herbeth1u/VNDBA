package org.vndba.app.navigation

import androidx.compose.runtime.Stable
import androidx.navigation3.runtime.NavKey
import org.vndba.feature.vndetails.VnDetailsKey

/**
 * Moves around the [NavigationState] (ARCH-NAV-3). It holds no state of its own, so a JVM test needs no Android.
 */
@Stable
class AppNavigator(
    val state: NavigationState,
) {
    /**
     * A top-level key switches destination and keeps every stack. Any other key is pushed on the stack of the current
     * destination.
     */
    fun navigate(key: NavKey) {
        if (key in state.backStacks.keys) {
            state.topLevelKey = key
        } else {
            state.backStacks.getValue(state.topLevelKey).add(key)
        }
    }

    /**
     * Like [navigate], but a key that is already on top of the stack of the current destination is not pushed again: a
     * double tap opens one screen.
     */
    fun navigateOnce(key: NavKey) {
        if (state.backStacks.getValue(state.topLevelKey).last() != key) navigate(key)
    }

    /**
     * The tap on the card of a VN (`ARCH-NAV-5`). The details on top of the current stack are removed first: with two
     * panes, the list is still on the screen beside them. A detail that is already on top is not opened again.
     */
    fun openDetails(key: VnDetailsKey) {
        val stack = state.backStacks.getValue(state.topLevelKey)
        if (stack.last() == key) return
        while (stack.last() is VnDetailsKey) stack.removeAt(stack.lastIndex)
        stack.add(key)
    }

    /**
     * Back pops the current stack, then goes to the start destination, then returns `false`: nothing is left to pop
     * and the caller lets the Activity finish (ARCH-NAV-3).
     */
    fun goBack(): Boolean {
        val stack = state.backStacks.getValue(state.topLevelKey)
        return when {
            stack.size > 1 -> {
                stack.removeAt(stack.lastIndex)
                true
            }

            state.topLevelKey != state.startKey -> {
                state.topLevelKey = state.startKey
                true
            }

            else -> {
                false
            }
        }
    }
}
