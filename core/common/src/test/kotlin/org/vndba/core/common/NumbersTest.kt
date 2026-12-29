package org.vndba.core.common

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Locale

class NumbersTest {
    private val defaultLocale = Locale.getDefault()

    @Before
    fun setUp() = Locale.setDefault(Locale.FRENCH)

    @After
    fun tearDown() = Locale.setDefault(defaultLocale)

    @Test
    fun aNumberIsWrittenInEnglish() {
        val table = mapOf(0 to "0", 999 to "999", 1_000 to "1,000", 11_748 to "11,748")

        for ((number, text) in table) assertEquals(text, formatInteger(number))
    }
}
