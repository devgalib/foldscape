package app.foldscape.engine.paper.actor

import app.foldscape.core.model.WallpaperSettings
import app.foldscape.engine.core.Atmosphere
import app.foldscape.engine.paper.film.Film
import app.foldscape.engine.paper.render.QuadBuffer
import app.foldscape.engine.theme.ControlTable
import app.foldscape.engine.theme.ThemeParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformerTest {
    private val theme =
        ThemeParser.parse(
            """
            {"schema": 1, "id": "play", "name": "Play", "tagline": "", "palette": "valley", "studio": true,
             "layers": [{"id": "stage", "depth": 0, "items": []}],
             "actors": [{"id": "pair", "name": "Pair", "behavior": "film", "layer": "stage", "art": [], "y": 0,
               "film": {"file": "x.flip", "poster": 0.7, "until": 9},
               "controls": [{"id": "loop", "kind": "toggle", "label": "Loop", "default": 0}]}]}
            """.trimIndent(),
        )
    private val controls = ControlTable(theme)
    private val film = Film(10, intArrayOf(0, 1), 10, 10, 0, 0, 10, IntArray(4) { it }, intArrayOf(3, 3, 3, 3), List(4) { emptyList() })
    private val pair = Performer(theme.actors[0], film, controls)
    private val frame = ActorFrame(Atmosphere())
    private val quads = QuadBuffer(1, 1f, 1f)

    /** Runs for [seconds] at the pace the performer asks for, and lists the drawings seen. */
    private fun play(seconds: Float): List<Int> {
        val seen = mutableListOf<Int>()
        var left = seconds
        while (left > 0f) {
            frame.dt = minOf(pair.wait(), 0.1f)
            pair.draw(quads, frame)
            if (seen.lastOrNull() != pair.drawing) seen += pair.drawing
            left -= frame.dt
        }
        return seen
    }

    @Test
    fun `it rests on the poster until it is asked to play`() {
        assertEquals(listOf(1), play(2f))
        assertTrue(pair.wait().isInfinite())
    }

    @Test
    fun `it plays once and comes back to the poster`() {
        pair.perform()
        assertEquals(listOf(1, 2, 3, 2, 1, 0, 1), play(6f))
        assertTrue(pair.wait().isInfinite())
    }

    @Test
    fun `a long sleep before the start skips nothing, and asking twice does not start over`() {
        play(0.1f)
        pair.perform()
        frame.dt = 1f
        pair.draw(quads, frame)
        assertEquals(1, pair.drawing)
        play(1f)
        pair.perform()
        play(2.4f)
        assertTrue("one performance is over", pair.wait().isInfinite())
    }

    @Test
    fun `it can go on for ever, and finishes the round when that is switched off`() {
        val key = WallpaperSettings.controlKey("play", "pair", "loop")
        controls.apply(mapOf(key to 1f))
        play(20.2f)
        assertTrue(pair.wait() < 1f)
        controls.apply(emptyMap())
        play(4f)
        assertEquals(1, pair.drawing)
        assertTrue(pair.wait().isInfinite())
    }
}
