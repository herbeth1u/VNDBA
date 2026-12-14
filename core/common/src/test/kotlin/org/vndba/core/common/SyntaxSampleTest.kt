package org.vndba.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyntaxSampleTest {
    @Test
    fun `a guard condition picks the right branch`() {
        assertEquals("negative", SyntaxSample.describe(-1))
        assertEquals("number", SyntaxSample.describe(1))
        assertEquals("empty", SyntaxSample.describe(""))
        assertEquals("text", SyntaxSample.describe("a"))
        assertEquals("other", SyntaxSample.describe(1.5))
    }

    @Test
    fun `a doubled dollar prefix keeps the single dollar literal`() {
        assertEquals("price: \$5, name: VNDBA", SyntaxSample.template("VNDBA"))
    }

    @Test
    fun `a non local continue and break find the first positive value`() {
        assertEquals(3, SyntaxSample.firstPositive(listOf(-2, 0, 3, 4)))
        assertNull(SyntaxSample.firstPositive(listOf(-2, 0)))
    }

    @Test
    fun `an explicit backing field is mutable inside and read only outside`() {
        SyntaxSample.addName("a")
        assertEquals(true, SyntaxSample.names.contains("a"))
    }

    // Spotless proof (QUAL-3): the test target has no line limit, so this overlong line must neither fail spotlessCheck nor be rewrapped.
    private val overlong = "0123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901234567890123456789"

    @Test
    fun `a test line over 120 columns is accepted by the test target`() {
        assertTrue(overlong.length > 120)
    }
}
