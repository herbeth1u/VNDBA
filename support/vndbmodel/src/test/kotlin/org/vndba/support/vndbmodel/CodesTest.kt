package org.vndba.support.vndbmodel

import org.junit.Assert.assertEquals
import org.junit.Test

class CodesTest {
    @Test
    fun aKnownCodeGivesItsEntry() {
        assertEquals(48, Platform.Known.entries.size)
        for (platform in Platform.Known.entries) assertEquals(platform, Platform.of(platform.code))
        assertEquals(57, Language.Known.entries.size)
        for (language in Language.Known.entries) assertEquals(language, Language.of(language.code))
        assertEquals(listOf(Spoiler.Known.None, Spoiler.Known.Minor, Spoiler.Known.Major), listOf(0, 1, 2).map(Spoiler::of))
    }

    @Test
    fun anUnknownCodeIsKept() {
        assertEquals(Platform.Unrecognised("abc"), Platform.of("abc"))
        assertEquals(Language.Unrecognised("xx"), Language.of("xx"))
        assertEquals(Spoiler.Unrecognised(9), Spoiler.of(9))
    }
}
