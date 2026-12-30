package app.foldscape.engine.theme

import app.foldscape.core.model.WallpaperSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeParserTest {
    private fun manifest(
        actorLayer: String = "road",
        default: String = "1",
        extra: String = "",
    ) = """
        {"schema": 1, "id": "t", "name": "T", "tagline": "", "palette": "p", $extra
         "layers": [{"id": "road", "depth": 0.5, "items": [
            {"type": "ridge", "shape": "flat", "base": 0.2, "height": 0, "ink": "ROAD"}]}],
         "actors": [{"id": "cars", "name": "Cars", "behavior": "traffic", "layer": "$actorLayer", "y": 0.2,
            "controls": [{"id": "speed", "kind": "slider", "label": "Speed", "default": $default, "max": 3},
                         {"id": "amount", "kind": "count", "label": "How many", "default": 3, "min": 1, "max": 8}]}]}
        """.trimIndent()

    private fun rejects(text: String) {
        assertThrows(IllegalArgumentException::class.java) { ThemeParser.parse(text) }
    }

    @Test
    fun `mistakes in a manifest are reported, not ignored`() {
        rejects(manifest(actorLayer = "raod"))
        rejects(manifest(default = "9"))
        rejects(manifest(extra = "\"tagliine\": 1,"))
        rejects(manifest().replace("\"traffic\"", "\"trafic\""))
        rejects(manifest().replace("\"schema\": 1", "\"schema\": 2"))
    }

    @Test
    fun `each actor keeps its own values`() {
        val theme = ThemeParser.parse(manifest())
        val table = ControlTable(theme)
        val speed = table.slot("cars", ControlId.SPEED)
        assertEquals(1f, table.read(speed, 0f), 0f)
        table.apply(mapOf(WallpaperSettings.controlKey("t", "cars", "speed") to 2.5f))
        assertEquals(2.5f, table.read(speed, 0f), 0f)
        assertEquals(3f, table.read(table.slot("cars", ControlId.AMOUNT), 0f), 0f)
        table.apply(emptyMap())
        assertEquals(1f, table.read(speed, 0f), 0f)
    }

    @Test
    fun `stored values cannot leave the allowed range`() {
        val table = ControlTable(ThemeParser.parse(manifest()))
        table.apply(mapOf("t/cars/speed" to 99f, "t/ghost/speed" to 1f))
        assertEquals(3f, table.read(table.slot("cars", ControlId.SPEED), 0f), 0f)
        assertEquals(0.7f, table.read(table.slot("cars", ControlId.SIZE), 0.7f), 0f)
    }

    @Test
    fun `ridges join up where they repeat`() {
        for (shape in RidgeShape.entries) {
            val spec = RidgeSpec(shape, base = 0.4f, height = 0.05f, waves = 4, seed = 9, ink = "HILL_1")
            val profile = RidgeProfile(spec, period = 1.8f)
            assertEquals("$shape", profile.heightAt(0f), profile.heightAt(1.7999f), 0.004f)
            assertTrue("$shape", (0..500).all { profile.heightAt(it * 0.0036f) in 0.32f..0.48f })
        }
    }

    @Test
    fun `a film needs its file and its behaviour`() {
        val film = manifest().replace("\"traffic\"", "\"film\"")
        rejects(film)
        val complete = film.replace("\"y\": 0.2,", "\"y\": 0.2, \"film\": {\"file\": \"a.flip\"},")
        assertEquals(
            "a.flip",
            ThemeParser
                .parse(complete)
                .actors[0]
                .film
                ?.file,
        )
        val tint = "{\"id\": \"t\", \"name\": \"T\", \"color\": 1}"
        rejects(complete.replace("\"a.flip\"", "\"a.flip\", \"tints\": [$tint, $tint]"))
        rejects(complete.replace("\"film\",", "\"walker\","))
    }
}
