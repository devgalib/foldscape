package app.foldscape.engine.paper.actor

import app.foldscape.core.model.WallpaperSettings
import app.foldscape.engine.core.Atmosphere
import app.foldscape.engine.paper.film.Film
import app.foldscape.engine.paper.render.QuadBuffer
import app.foldscape.engine.theme.ControlTable
import app.foldscape.engine.theme.ThemeParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformerTest {
    private val theme =
        ThemeParser.parse(
            """
            {"schema": 1, "id": "play", "name": "Play", "tagline": "", "palette": "valley",
             "layers": [{"id": "stage", "depth": 0, "items": []}],
             "actors": [{"id": "pair", "name": "Pair", "behavior": "film", "layer": "stage", "art": [], "y": 0,
               "film": {"file": "x.flip", "poster": 0.7, "until": 9, "tints": [{"id": "coat", "name": "Coat", "color": 1}, {"id": "all", "name": "Scene"}]},
               "controls": [{"id": "visible", "kind": "toggle", "label": "Show", "default": 1},
                            {"id": "speed", "kind": "slider", "label": "Speed", "default": 1, "min": 0, "max": 2}]}]}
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
    fun `it starts on the poster and never stops`() {
        assertEquals(1, pair.drawing)
        val seen = play(60f)
        assertEquals(listOf(1, 2, 3, 2, 1, 0, 1, 2), seen.take(8))
        assertTrue("still dancing after a minute", seen.size > 100 && pair.wait() < 1f)
    }

    @Test
    fun `it asks for nothing while it is switched off or frozen`() {
        play(1f)
        controls.apply(mapOf(WallpaperSettings.controlKey("play", "pair", "speed") to 0f))
        assertTrue(pair.wait().isInfinite())
        controls.apply(mapOf(WallpaperSettings.controlKey("play", "pair", "visible") to 0f))
        pair.shown = false
        pair.draw(quads, frame)
        assertTrue(pair.wait().isInfinite())
    }

    @Test
    fun `a tint without a colour stands for the scene`() {
        val chosen = mapOf("coat" to 7, "all" to 9)
        assertEquals(listOf(0, 7), pair.colors { chosen[it] }.toList())
        assertEquals(9, pair.scenery { chosen[it] })
        assertNull(pair.scenery { null })
    }
}
