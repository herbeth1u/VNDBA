package org.vndba.app.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.feature.explore.ExploreKey
import org.vndba.feature.login.LoginKey
import org.vndba.feature.search.SearchKey
import org.vndba.feature.settings.SettingsKey
import org.vndba.feature.vndetails.VnDetailsKey
import org.vndba.feature.vnlist.VnListKey
import org.vndba.support.vndbmodel.VnId

/** ARCH-NAV-3 on the JVM: switching, per-stack back, the start destination and the exit. No Android is involved. */
class AppNavigatorTest {
    /** Stands for a detail key of a later lot: a key that is not top-level. */
    private data class DetailKey(
        val id: Int,
    ) : NavKey

    private val topLevel: List<NavKey> = listOf(VnListKey, SearchKey, ExploreKey, SettingsKey)

    private fun navigator(isFromLink: Boolean = false): AppNavigator {
        val stacks: Map<NavKey, MutableList<NavKey>> = topLevel.associateWith { mutableListOf(it) }
        return AppNavigator(NavigationState(VnListKey, mutableStateOf<NavKey>(VnListKey), stacks, isFromLink))
    }

    private fun AppNavigator.displayed(): List<NavKey> = state.stacksInUse.flatMap { state.backStacks.getValue(it) }

    @Test
    fun startsOnMyVnListWithOnlyItsBaseEntryDisplayed() {
        val navigator = navigator()

        assertEquals(VnListKey, navigator.state.topLevelKey)
        assertEquals(listOf<NavKey>(VnListKey), navigator.displayed())
        assertTrue(navigator.state.atBase)
    }

    @Test
    fun theFourDestinationsAreInTheOrderOfArchNav2() {
        assertEquals(topLevel, TopLevelKeys)
        assertEquals(VnListKey, StartKey)
    }

    @Test
    fun switchingDestinationKeepsEveryStackAndDisplaysTheStartStackUnderTheCurrentOne() {
        val navigator = navigator()
        navigator.navigate(SearchKey)
        navigator.navigate(DetailKey(7))
        navigator.navigate(ExploreKey)
        navigator.navigate(SearchKey)

        assertEquals(listOf<NavKey>(SearchKey, DetailKey(7)), navigator.state.backStacks.getValue(SearchKey))
        assertEquals(listOf<NavKey>(VnListKey, SearchKey, DetailKey(7)), navigator.displayed())
        assertFalse(navigator.state.atBase)
    }

    @Test
    fun aKeyThatIsNotTopLevelIsPushedOnTheStackOfTheCurrentDestination() {
        val navigator = navigator()
        navigator.navigate(DetailKey(1))
        navigator.navigate(SearchKey)
        navigator.navigate(DetailKey(2))

        assertEquals(listOf<NavKey>(VnListKey, DetailKey(1)), navigator.state.backStacks.getValue(VnListKey))
        assertEquals(listOf<NavKey>(SearchKey, DetailKey(2)), navigator.state.backStacks.getValue(SearchKey))
    }

    @Test
    fun backPopsTheCurrentStackThenGoesToTheStartDestinationThenExits() {
        val navigator = navigator()
        navigator.navigate(SettingsKey)
        navigator.navigate(DetailKey(3))

        assertTrue(navigator.goBack())
        assertEquals(SettingsKey, navigator.state.topLevelKey)
        assertEquals(listOf<NavKey>(SettingsKey), navigator.state.backStacks.getValue(SettingsKey))

        assertTrue(navigator.goBack())
        assertEquals(VnListKey, navigator.state.topLevelKey)
        assertTrue(navigator.state.atBase)

        // At the base of the start destination nothing is left to pop: the caller lets the Activity finish.
        assertFalse(navigator.goBack())
        assertEquals(VnListKey, navigator.state.topLevelKey)
    }

    @Test
    fun poppingADetailDoesNotTouchTheOtherStacks() {
        val navigator = navigator()
        navigator.navigate(DetailKey(1))
        navigator.navigate(SearchKey)
        navigator.navigate(DetailKey(2))

        navigator.goBack()

        assertEquals(listOf<NavKey>(VnListKey, DetailKey(1)), navigator.state.backStacks.getValue(VnListKey))
        assertEquals(listOf<NavKey>(SearchKey), navigator.state.backStacks.getValue(SearchKey))
    }

    @Test
    fun navigateOnceDoesNotPushTheSameKeyTwice() {
        val navigator = navigator()
        navigator.navigateOnce(LoginKey)
        navigator.navigateOnce(LoginKey)
        assertEquals(listOf<NavKey>(VnListKey, LoginKey), navigator.state.backStacks.getValue(VnListKey))

        // A top-level key switches destination, and the other stack can hold the same key.
        navigator.navigateOnce(SettingsKey)
        assertEquals(SettingsKey, navigator.state.topLevelKey)
        navigator.navigateOnce(LoginKey)
        navigator.navigateOnce(LoginKey)
        assertEquals(listOf<NavKey>(SettingsKey, LoginKey), navigator.state.backStacks.getValue(SettingsKey))
        assertEquals(listOf<NavKey>(VnListKey, LoginKey), navigator.state.backStacks.getValue(VnListKey))

        assertTrue(navigator.goBack())
        assertEquals(SettingsKey, navigator.state.topLevelKey)
        assertEquals(listOf<NavKey>(SettingsKey), navigator.state.backStacks.getValue(SettingsKey))

        navigator.navigateOnce(VnListKey)
        assertTrue(navigator.goBack())
        assertTrue(navigator.state.atBase)
    }

    /** `L8-I7`, `ARCH-NAV-5`. */
    @Test
    fun theDetailsAreStackedAndBackReturnsToThePreviousOne() {
        val a = VnDetailsKey(VnId(1))
        val b = VnDetailsKey(VnId(2))
        val navigator = navigator()
        val stack = navigator.state.backStacks.getValue(VnListKey)

        // The same card tapped twice opens one page. A detail that is under another one is opened again.
        for (key in listOf(a, a, b, b, a)) navigator.navigateOnce(key)
        assertEquals(listOf(VnListKey, a, b, a), stack)

        assertTrue(navigator.goBack())
        assertEquals(listOf(VnListKey, a, b), stack)
        assertTrue(navigator.goBack())
        assertEquals(listOf(VnListKey, a), stack)
        assertTrue(navigator.goBack())
        assertTrue(navigator.state.atBase)
    }

    /** `ARCH-NAV-5`, `ARCH-NAV-15`. */
    @Test
    fun aLinkOfTheAppStacksItsPageOnce() {
        val v17 = VnDetailsKey(VnId(17))
        val v18 = VnDetailsKey(VnId(18))
        val navigator = navigator()
        navigator.navigate(SearchKey)
        val stack = navigator.state.backStacks.getValue(SearchKey)

        assertTrue(navigator.openLink("https://vndb.org/v17"))
        assertEquals(listOf(SearchKey, v17), stack)
        assertTrue(navigator.openLink("https://vndb.org/v17"))
        assertEquals(listOf(SearchKey, v17), stack)
        assertTrue(navigator.openLink("https://vndb.org/v18"))
        assertEquals(listOf(SearchKey, v17, v18), stack)

        assertFalse(navigator.openLink("https://vndb.org/c17"))
        assertEquals(SearchKey, navigator.state.topLevelKey)
        assertEquals(listOf(VnListKey, SearchKey, v17, v18), navigator.displayed())
    }

    /** `ARCH-NAV-15`. */
    @Test
    fun onlyThePageOfALinkIsAtTheLink() {
        val navigator = navigator(isFromLink = true)
        assertFalse(navigator.state.atLink)

        navigator.navigate(VnDetailsKey(VnId(17)))
        assertTrue(navigator.state.atLink)

        navigator.navigate(VnDetailsKey(VnId(18)))
        assertFalse(navigator.state.atLink)
        navigator.goBack()
        assertTrue(navigator.state.atLink)

        navigator.navigate(SearchKey)
        assertFalse(navigator.state.atLink)

        val withoutALink = navigator()
        withoutALink.navigate(VnDetailsKey(VnId(17)))
        assertFalse(withoutALink.state.atLink)
    }

    @Test
    fun theStartDestinationIsNotAtBaseWhileADetailIsOpenOnIt() {
        val navigator = navigator()
        navigator.navigate(DetailKey(1))
        navigator.navigate(DetailKey(2))

        assertFalse(navigator.state.atBase)
        assertTrue(navigator.goBack())
        assertTrue(navigator.goBack())
        assertTrue(navigator.state.atBase)
    }
}
