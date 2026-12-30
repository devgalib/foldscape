package app.foldscape.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LookTest {
    private val evening =
        WallpaperSettings(
            themeId = "harbor",
            palette = PaletteChoice.AUTUMN,
            sky = SkyMode.DUSK,
            motion = MotionSettings(speed = 0.5f, rest = true),
            power = PowerProfile.SMOOTH,
            controls = mapOf("harbor/boats/amount" to 5f, "valley/cars/speed" to 2f),
        )

    @Test
    fun `a look holds one scene`() =
        assertEquals(
            setOf("harbor/boats/amount"),
            Look
                .of(1, " Evening ", evening)
                .settings.controls.keys,
        )

    @Test
    fun `applying it brings the picture back and leaves the phone alone`() {
        val now =
            WallpaperSettings(
                dailyScene = true,
                power = PowerProfile.SAVER,
                controls = mapOf("harbor/boats/amount" to 1f, "harbor/gulls/speed" to 3f, "valley/cars/speed" to 0.5f),
            )
        val back = Look.of(1, "Evening", evening).applyTo(now)
        assertEquals("harbor", back.themeId)
        assertEquals(SkyMode.DUSK, back.sky)
        assertEquals(0.5f, back.motion.speed)
        assertFalse(back.dailyScene || back.motion.rest)
        assertEquals(PowerProfile.SAVER, back.power)
        assertEquals("only its own scene is reset", mapOf("harbor/boats/amount" to 5f, "valley/cars/speed" to 0.5f), back.controls)
    }

    @Test
    fun `it knows when it is on`() {
        val look = Look.of(1, "Evening", evening)
        assertTrue(look.isShownBy(evening))
        assertTrue(look.isShownBy(evening.copy(power = PowerProfile.SAVER)))
        assertFalse(look.isShownBy(evening.copy(sky = SkyMode.NIGHT)))
    }
}
