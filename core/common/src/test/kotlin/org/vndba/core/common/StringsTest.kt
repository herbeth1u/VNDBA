package org.vndba.core.common

import org.junit.Assert.assertEquals
import org.junit.Test

class StringsTest {
    @Test
    fun `a short text is returned as it is`() {
        assertEquals("abc", "abc".ellipsize(3))
    }

    @Test
    fun `a long text is cut and ends with an ellipsis`() {
        assertEquals("ab…", "abcdef".ellipsize(3))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a length below one is refused`() {
        "abc".ellipsize(0)
    }
}
