package app.foldscape.wallpaper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomePagesTest {
    private val pages = HomePages()

    private fun share(
        offset: Float,
        step: Float,
        rightToLeft: Boolean = false,
    ) = pages.mainPageShare(offset, step, rightToLeft)

    @Test
    fun `only the first page is the main page`() {
        assertEquals(1f, share(0f, 0.1f), 0f)
        assertEquals(0f, share(0.1f, 0.1f), 0f)
        assertEquals(0f, share(0.9f, 0.1f), 0f)
        assertEquals("back again", 1f, share(0f, 0.1f), 0f)
    }

    @Test
    fun `it fades under the finger and is gone before the icons of the next page arrive`() {
        val swipe = (0..10).map { share(it / 40f, 0.25f) }
        assertTrue(swipe.toString(), swipe.zipWithNext().all { (a, b) -> a >= b })
        assertTrue(swipe[2] in 0.3f..0.95f)
        assertEquals(0f, swipe[5], 0.001f)
    }

    @Test
    fun `two pages work, and the last one counts when reading from right to left`() {
        assertEquals(1f, share(0f, 1f), 0f)
        assertEquals(0f, share(1f, 1f), 0f)
        assertEquals(1f, share(1f, 1f, rightToLeft = true), 0f)
        assertEquals(0f, share(0f, 1f, rightToLeft = true), 0f)
    }

    @Test
    fun `a launcher without pages always shows the clock`() {
        assertEquals(1f, share(0.5f, 0f), 0f)
        assertEquals(1f, share(0f, -1f), 0f)
        assertEquals("one page in the middle", 1f, HomePages().mainPageShare(0.5f, 1f, false), 0f)
    }
}
