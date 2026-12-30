package app.foldscape.engine.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AtmosphereTest {
    private fun at(
        elevation: Float,
        progress: Float = 0.5f,
    ) = Atmosphere().apply { setSun(elevation, progress) }

    @Test
    fun `noon is bright and midnight is dark`() {
        assertEquals(0f, at(50f).night, 0f)
        assertEquals(1f, at(-40f, 0f).night, 0f)
        assertEquals(0f, at(50f).glow, 0f)
    }

    @Test
    fun `the horizon glows, pink before noon`() {
        assertTrue(at(0f, 0.25f).glow > 0.9f)
        assertTrue(at(0f, 0.25f).morning)
        assertTrue(!at(0f, 0.75f).morning)
    }

    @Test
    fun `daylight never jumps`() {
        var last = at(-30f).night
        for (step in 1..600) {
            val night = at(-30f + step * 0.1f).night
            assertEquals(last, night, 0.02f)
            last = night
        }
    }

    @Test
    fun `rain never falls from a clear sky`() {
        val shower =
            at(50f).apply {
                clouds = 0f
                rain = 0.5f
            }
        assertTrue(shower.ceiling > 0.5f)
        assertEquals(0f, at(50f).apply { clouds = 0.1f }.ceiling, 0f)
    }
}
