package org.vndba.support.vndbmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LabelIdTest {
    @Test
    fun anIdGivesItsKindOfLabel() {
        assertEquals(LabelId.BuiltIn.entries, (1..6).map { LabelId.of(it) })
        for (id in listOf(-1, 0, 7, 8, 9)) assertEquals(LabelId.Other(id), LabelId.of(id))
        for (id in listOf(10, 123)) assertEquals(LabelId.Custom(id), LabelId.of(id))
        for (id in -1..12) assertEquals(id, LabelId.of(id).id)
    }

    @Test
    fun aCustomLabelStartsAtTen() {
        assertThrows(IllegalArgumentException::class.java) { LabelId.Custom(9) }
    }
}
