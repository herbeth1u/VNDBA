package org.vndba.app.navigation

import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.window.core.layout.WindowSizeClass
import org.junit.Assert.assertEquals
import org.junit.Test

/** `ARCH-NAV-8` and `UI-2`: the width alone decides between the bottom bar and the rail, whatever the height. */
class NavigationSuiteLayoutTest {
    @Test
    fun `below 600 dp of width the bottom bar is used`() {
        assertEquals(NavigationSuiteType.NavigationBar, navigationSuiteLayoutFor(WindowSizeClass(599, 900)))
        assertEquals(NavigationSuiteType.NavigationBar, navigationSuiteLayoutFor(WindowSizeClass(360, 800)))
    }

    @Test
    fun `from 600 dp of width the rail is used`() {
        assertEquals(NavigationSuiteType.NavigationRail, navigationSuiteLayoutFor(WindowSizeClass(600, 900)))
        assertEquals(NavigationSuiteType.NavigationRail, navigationSuiteLayoutFor(WindowSizeClass(840, 1000)))
    }

    @Test
    fun `a compact height does not change the width rule`() {
        // A phone in landscape: 915 by 412 dp. The scaffold default would pick the bottom bar here.
        assertEquals(NavigationSuiteType.NavigationRail, navigationSuiteLayoutFor(WindowSizeClass(915, 412)))
        assertEquals(NavigationSuiteType.NavigationRail, navigationSuiteLayoutFor(WindowSizeClass(600, 412)))
        assertEquals(NavigationSuiteType.NavigationBar, navigationSuiteLayoutFor(WindowSizeClass(599, 412)))
    }
}
