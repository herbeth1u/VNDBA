package org.vndba.core.ui.glass

import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassRingTest {
    @Test
    fun theRingsBendTheEdgeOnly() {
        val sizes = listOf(Size(400f, 56f), Size(80f, 32f), Size(40f, 40f))
        // The band and the power of each style of `:domain:designsystem`.
        val styles = listOf(16f to 24f, 16f to 20f, 10f to 12f, 12f to 12f)
        for (size in sizes) {
            for ((band, power) in styles) {
                val case = "$size, band $band, power $power"
                val rings = List(GLASS_RINGS) { glassRing(it, size, band, power) }

                assertEquals(case, 0f, rings.first().inset, 0f)
                for ((outer, inner) in rings.zipWithNext()) {
                    assertTrue(case, inner.inset > outer.inset)
                    assertTrue(case, inner.scaleX <= outer.scaleX)
                    assertTrue(case, inner.scaleY <= outer.scaleY)
                }
                assertTrue(case, rings.last().inset < band)
                rings.forEach {
                    assertTrue(case, it.scaleX in 1f..5f)
                    assertTrue(case, it.scaleY in 1f..5f)
                }
                assertEquals(case, 1f, rings.last().scaleX, 0f)
                assertEquals(case, 1f, rings.last().scaleY, 0f)
            }
        }
    }
}
