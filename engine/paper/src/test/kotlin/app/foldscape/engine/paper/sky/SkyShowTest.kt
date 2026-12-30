package app.foldscape.engine.paper.sky

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyShowTest {
    @Test
    fun `a display keeps going, with rests, and never holds too many shells`() {
        val show = Fireworks()
        var lit = 0
        var dark = 0
        repeat(3_000) {
            show.advance(0.05f)
            if (show.burning) lit++ else dark++
            for (shell in show.shells) if (shell.burning) assertTrue(shell.x in 0f..1f && shell.y in 0.6f..1f)
        }
        assertTrue("lit for $lit of 3000 frames", lit > 1_500)
        assertTrue("dark for $dark of 3000 frames", dark > 60)
    }

    @Test
    fun `a tapped firework climbs, bursts where it was asked to and burns out`() {
        val show = Fireworks()
        show.launch(0.25f, 0.8f)
        val shell = show.shells.first(Fireworks.Shell::burning)
        assertEquals(0f, shell.climb, 0.001f)
        assertEquals(0.25f, shell.x, 0f)
        assertEquals(0.8f, shell.y, 0f)
        repeat(20) { show.launch(0.5f, 0.5f) }
        assertEquals(Fireworks.MAX_SHELLS, show.shells.count(Fireworks.Shell::burning))
        assertTrue(shell.kind.reach(shell.kind.life) in 0.9f..1f)
    }

    @Test
    fun `shooting stars are rare, short and fall`() {
        val sky = Meteors()
        var falls = 0
        var frames = 0
        var before = Float.MAX_VALUE
        var wasFalling = false
        repeat(12_000) {
            sky.advance(0.05f, aspect = 0.45f)
            if (sky.falling) {
                frames++
                if (!wasFalling) falls++ else assertTrue("always downwards", sky.y < before)
                before = sky.y
                assertTrue(sky.brightness in 0f..1f && sky.tail in 0f..1f)
            }
            wasFalling = sky.falling
        }
        assertTrue("$falls in ten minutes", falls in 10..25)
        assertTrue(frames <= falls * 20)
        assertFalse(sky.brightness > 0f && !sky.falling)
    }
}
