package app.foldscape.wallpaper

import app.foldscape.core.model.RareMoment
import app.foldscape.themes.Season
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class RareMomentsTest {
    private fun now(
        time: LocalDateTime = LocalDateTime.of(2027, 1, 10, 22, 0),
        season: Season = Season.WINTER,
        sun: Float = -40f,
        clouds: Float = 0.2f,
        rain: Float = 0f,
        sinceRain: Float = Float.POSITIVE_INFINITY,
        north: Boolean = true,
        meadow: Boolean = true,
    ) = RareMoments.Conditions(time, season, sun, clouds, rain, snow = 0f, wind = 0.3f, sinceRain, north, meadow)

    private fun natural(
        moment: RareMoment,
        now: RareMoments.Conditions,
    ) = RareMoments.strength(moment, RareMoment.NATURE, now)

    /** Share of the evenings of one season on which [moment] appears at all. */
    private fun evenings(
        moment: RareMoment,
        season: Season,
    ) = (0 until 90)
        .count { day ->
            (0 until 5).any { hour -> natural(moment, now(LocalDateTime.of(2027, 1, 1, 19, 0).plusDays(day.toLong()).plusHours(hour.toLong()), season)) > 0.3f }
        } / 90f

    @Test
    fun `a rainbow needs a shower that has just passed and a low sun`() {
        assertTrue(natural(RareMoment.RAINBOW, now(sun = 25f, sinceRain = 2f)) > 0.9f)
        assertEquals("still raining", 0f, natural(RareMoment.RAINBOW, now(sun = 25f, sinceRain = 0f, rain = 0.4f)), 0f)
        assertEquals("long ago", 0f, natural(RareMoment.RAINBOW, now(sun = 25f, sinceRain = 60f)), 0f)
        assertEquals("sun too high", 0f, natural(RareMoment.RAINBOW, now(sun = 60f, sinceRain = 2f)), 0f)
        assertEquals("night", 0f, natural(RareMoment.RAINBOW, now(sinceRain = 2f)), 0f)
        assertEquals("no rain at all", 0f, natural(RareMoment.RAINBOW, now(sun = 25f)), 0f)
    }

    @Test
    fun `northern lights come on some winter nights only`() {
        assertTrue(evenings(RareMoment.AURORA, Season.WINTER) in 0.2f..0.5f)
        assertEquals(0f, evenings(RareMoment.AURORA, Season.SUMMER), 0f)
        assertEquals(0f, natural(RareMoment.AURORA, now(north = false)), 0f)
    }

    @Test
    fun `fireflies come on some warm evenings only`() {
        assertTrue(evenings(RareMoment.FIREFLIES, Season.SUMMER) in 0.35f..0.65f)
        assertEquals(0f, evenings(RareMoment.FIREFLIES, Season.WINTER), 0f)
    }

    @Test
    fun `a wish overrules nature`() {
        val noon = now(sun = 60f, season = Season.SUMMER)
        assertEquals(1f, RareMoments.strength(RareMoment.AURORA, RareMoment.AURORA, noon), 0f)
        assertEquals(0f, RareMoments.strength(RareMoment.RAINBOW, RareMoment.AURORA, noon), 0f)
        assertEquals(0f, RareMoments.strength(RareMoment.RAINBOW, RareMoment.NONE, now(sun = 25f, sinceRain = 2f)), 0f)
    }
}
