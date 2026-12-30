package app.foldscape.wallpaper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LeanTest {
    private val second = 1_000_000_000L

    @Test
    fun `however the phone is held counts as level`() {
        val lean = Lean()
        assertEquals(0f, lean.update(3f, 0), 0f)
        assertEquals(0f, lean.update(3f, second), 0.001f)
    }

    @Test
    fun `a lean shows at once and fades while it lasts`() {
        val lean = Lean()
        lean.update(0f, 0)
        val first = lean.update(2.25f, second / 15)
        assertEquals(0.5f, first, 0.02f)
        var last = first
        for (i in 1..30) last = lean.update(2.25f, second / 15 + i * second)
        assertTrue("still $last after half a minute", last < 0.02f)
        assertEquals("back again leans the other way", -0.5f, lean.update(0f, 31 * second), 0.1f)
    }

    @Test
    fun `it never goes past the end`() {
        val lean = Lean()
        lean.update(0f, 0)
        assertEquals(1f, lean.update(9.8f, 1), 0f)
        assertEquals(-1f, lean.update(-9.8f, 2), 0f)
    }
}
