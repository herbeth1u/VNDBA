package org.vndba.domain.designsystem.scroller

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * H4 of lot L1, on the JVM: what the scroller tells accessibility services. The receiver records what is set on it,
 * the way a semantics node does, so no Compose UI test library and no Robolectric are needed. The composed node on a
 * device is not covered by this test.
 */
class FastScrollerSemanticsTest {
    private class RecordingReceiver : SemanticsPropertyReceiver {
        val values = mutableMapOf<SemanticsPropertyKey<*>, Any?>()

        override fun <T> set(
            key: SemanticsPropertyKey<T>,
            value: T,
        ) {
            values[key] = value
        }

        @Suppress("UNCHECKED_CAST")
        operator fun <T> get(key: SemanticsPropertyKey<T>): T? = values[key] as T?
    }

    private fun record(
        position: Float = 0.25f,
        stateText: String? = "M",
        onPositionRequested: (Float) -> Unit = {},
    ) = RecordingReceiver().apply {
        fastScrollerSemantics("Scroll position", position, stateText, onPositionRequested)
    }

    @Test
    fun exposesARangeFromZeroToOneAtThePositionOfTheList() {
        val range = record(position = 0.25f)[SemanticsProperties.ProgressBarRangeInfo]

        assertNotNull(range)
        assertEquals(0.25f, range!!.current, 0f)
        assertEquals(0f, range.range.start, 0f)
        assertEquals(1f, range.range.endInclusive, 0f)
    }

    @Test
    fun keepsTheCurrentValueInsideTheRange() {
        assertEquals(1f, record(position = 3f)[SemanticsProperties.ProgressBarRangeInfo]!!.current, 0f)
        assertEquals(0f, record(position = -1f)[SemanticsProperties.ProgressBarRangeInfo]!!.current, 0f)
    }

    @Test
    fun namesTheControlAndSaysWhereTheListIs() {
        val semantics = record(stateText = "M")

        assertEquals(listOf("Scroll position"), semantics[SemanticsProperties.ContentDescription])
        assertEquals("M", semantics[SemanticsProperties.StateDescription])
    }

    @Test
    fun hasNoStateDescriptionWhenThereIsNoLabel() {
        assertNull(record(stateText = null)[SemanticsProperties.StateDescription])
    }

    @Test
    fun hasASetProgressActionThatMovesTheList() {
        val requested = mutableListOf<Float>()
        val action = record(onPositionRequested = { requested += it })[SemanticsActions.SetProgress]

        assertNotNull(action)
        assertTrue(action!!.action!!(0.4f))
        assertEquals(listOf(0.4f), requested)
    }

    @Test
    fun clampsTheRequestedPositionToTheRange() {
        val requested = mutableListOf<Float>()
        val set = record(onPositionRequested = { requested += it })[SemanticsActions.SetProgress]!!.action!!

        assertTrue(set(7f))
        assertTrue(set(-2f))

        assertEquals(listOf(1f, 0f), requested)
        assertFalse(requested.any { it < 0f || it > 1f })
    }
}
