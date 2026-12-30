package app.foldscape.engine.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicIntegerArray

class HelpersTest {
    @Test
    fun `every piece of work is done exactly once`() {
        for (workers in listOf(1, 3, 8)) {
            val done = AtomicIntegerArray(100)
            shareOut(100, workers, prepare = {}) { _, index -> done.incrementAndGet(index) }
            for (i in 0 until 100) assertEquals("piece $i with $workers workers", 1, done[i])
        }
    }

    @Test
    fun `nothing to do is no problem`() = shareOut(0, 4, prepare = {}) { _, _ -> error("there is no work") }

    @Test
    fun `no more workers than pieces`() {
        val prepared = AtomicInteger()
        shareOut(2, 6, prepare = { prepared.incrementAndGet() }) { _, _ -> }
        assertEquals(2, prepared.get())
    }

    @Test
    fun `a failure reaches the caller`() {
        assertThrows(IllegalStateException::class.java) { shareOut(20, 4, prepare = {}) { _, index -> check(index != 7) } }
        assertThrows(IllegalStateException::class.java) { Ahead { error("failed") }.get() }
    }
}
