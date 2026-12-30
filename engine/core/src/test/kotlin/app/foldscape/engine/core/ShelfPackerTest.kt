package app.foldscape.engine.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfPackerTest {
    @Test
    fun `rectangles keep their size and never overlap`() {
        val random = SeededRandom(3)
        val sizes = List(80) { 4 + random.index(90) to 4 + random.index(120) }
        val placed = requireNotNull(ShelfPacker.pack(sizes, 1024, 1024))
        for ((i, a) in placed.withIndex()) {
            assertEquals(sizes[i], a.width to a.height)
            assertTrue(a.x >= 0 && a.y >= 0 && a.x + a.width <= 1024 && a.y + a.height <= 1024)
            for (b in placed.drop(i + 1)) {
                val apart = a.x + a.width <= b.x || b.x + b.width <= a.x || a.y + a.height <= b.y || b.y + b.height <= a.y
                assertFalse("overlap", !apart)
            }
        }
    }

    @Test
    fun `reports when the atlas is too small`() {
        assertNull(ShelfPacker.pack(listOf(200 to 10), 128, 128))
        assertNull(ShelfPacker.pack(List(20) { 60 to 60 }, 128, 128))
    }
}
