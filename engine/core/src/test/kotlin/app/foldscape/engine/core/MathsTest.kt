package app.foldscape.engine.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MathsTest {
    @Test
    fun `wrap stays inside its range`() {
        for (value in listOf(-7.3f, -1e-9f, 0f, 1.9f, 2f, 1234.5f)) {
            assertTrue("$value", wrap(value, 2f) in 0f..<2f)
        }
        assertEquals(1.5f, wrap(-0.5f, 2f), 1e-6f)
    }

    @Test
    fun `approach does not depend on the frame rate`() {
        var fine = 0f
        repeat(60) { fine = approach(fine, 1f, 0.4f, 1f / 60f) }
        var coarse = 0f
        repeat(15) { coarse = approach(coarse, 1f, 0.4f, 1f / 15f) }
        assertEquals(fine, coarse, 1e-4f)
    }

    @Test
    fun `random numbers repeat for a seed and cover the range`() {
        val a = SeededRandom(7)
        val b = SeededRandom(7)
        val values = List(2000) { a.nextFloat() }
        assertEquals(values, List(2000) { b.nextFloat() })
        assertNotEquals(values.first(), SeededRandom(8).nextFloat())
        assertTrue(values.all { it in 0f..<1f })
        assertEquals(0.5, values.average(), 0.03)
    }
}
