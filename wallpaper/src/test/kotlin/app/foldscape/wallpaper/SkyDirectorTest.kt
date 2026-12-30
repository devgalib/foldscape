package app.foldscape.wallpaper

import app.foldscape.core.model.Place
import app.foldscape.core.model.SkyMode
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.core.model.WeatherMood
import app.foldscape.core.model.WeatherSettings
import app.foldscape.engine.core.Atmosphere
import app.foldscape.themes.Season
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SkyDirectorTest {
    private fun season(
        date: String,
        latitude: Double,
        longitude: Double,
    ) = SkyDirector.season(Instant.parse("${date}T12:00:00Z").toEpochMilli(), Place("", latitude, longitude))

    @Test
    fun `seasons follow the place, not only the calendar`() {
        assertEquals(Season.MONSOON, season("2026-07-15", 27.2, 78.0))
        assertEquals(Season.SUMMER, season("2026-07-15", 46.6, 7.9))
        assertEquals(Season.WINTER, season("2026-07-15", -33.9, 151.2))
        assertEquals(Season.WINTER, season("2026-01-15", 27.2, 78.0))
    }

    private fun under(mood: WeatherMood): Pair<SkyDirector, Atmosphere> {
        val air = Atmosphere()
        val sky = SkyDirector(air)
        sky.aim(WallpaperSettings(sky = SkyMode.DAY, weather = mood.applyTo(WeatherSettings())), null, 0L, turned = false)
        sky.settle()
        sky.advance(0.05f)
        return sky to air
    }

    @Test
    fun `weather overrules the season`() {
        assertEquals(Season.MONSOON, under(WeatherMood.MONSOON).first.seasonUnder(Season.WINTER))
        assertEquals(Season.WINTER, under(WeatherMood.SNOWFALL).first.seasonUnder(Season.SUMMER))
        assertEquals(Season.SPRING, under(WeatherMood.DRIZZLE).first.seasonUnder(Season.SPRING))
    }

    @Test
    fun `a still shows its weather at once`() {
        val storm = under(WeatherMood.STORM).second
        assertTrue(storm.ceiling > 0.95f && storm.flash > 0.3f && storm.runoff > 0.5f)
        assertTrue(under(WeatherMood.SUNNY).second.sunshine > 0.9f)
        assertTrue(under(WeatherMood.BLIZZARD).second.snowCover > 0.9f)
    }
}
