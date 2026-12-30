package app.foldscape.wallpaper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaceTest {
    private val pace = Pace()

    private fun run(
        seconds: Float,
        mayRest: Boolean = true,
    ) = repeat((seconds * 20f).toInt()) { pace.advance(0.05f, mayRest) }

    @Test
    fun `a scene that may not rest never slows down`() {
        run(seconds = 3_600f, mayRest = false)
        assertEquals(1f, pace.speed, 0f)
    }

    @Test
    fun `left alone it keeps going for ten seconds and then stops for good`() {
        run(9.9f)
        assertEquals(1f, pace.speed, 0f)
        run(2f)
        assertTrue(pace.speed in 0.1f..0.9f)
        run(3f)
        assertTrue(pace.isStopped)
        run(3_600f)
        assertTrue(pace.isStopped)
    }

    @Test
    fun `it slows down without a jolt`() {
        run(10f)
        var last = pace.speed
        repeat(100) {
            pace.advance(0.05f, mayRest = true)
            assertTrue(last - pace.speed in 0f..0.03f)
            last = pace.speed
        }
    }

    @Test
    fun `it picks up at once when somebody returns`() {
        run(20f)
        pace.wake()
        pace.advance(0.05f, mayRest = true)
        assertFalse(pace.isStopped)
        run(1f)
        assertEquals(1f, pace.speed, 0f)
    }
}
