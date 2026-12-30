package app.foldscape.feature.studio

import app.foldscape.core.model.Festivity
import app.foldscape.core.model.RareMoment
import app.foldscape.core.model.SkyMode
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.core.model.WeatherMood
import org.junit.Assert.assertEquals
import org.junit.Test

class ChoicesTest {
    private val settings = WallpaperSettings()

    @Test
    fun `daylight ends the northern lights and the fireworks`() {
        assertEquals(RareMoment.NATURE, settings.choose(RareMoment.AURORA).choose(SkyMode.DAY).rareMoment)
        assertEquals(Festivity.CALENDAR, settings.choose(Festivity.NEW_YEAR).choose(SkyMode.DAY).festivity)
        assertEquals("lanterns hang at any hour", Festivity.EID, settings.choose(Festivity.EID).choose(SkyMode.DAY).festivity)
    }

    @Test
    fun `rain ends the rainbow`() = assertEquals(RareMoment.NATURE, settings.choose(RareMoment.RAINBOW).choose(WeatherMood.MONSOON).rareMoment)

    @Test
    fun `a rainbow ends the fireworks and the other way round`() {
        assertEquals(Festivity.CALENDAR, settings.choose(Festivity.NEW_YEAR).choose(RareMoment.RAINBOW).festivity)
        assertEquals(RareMoment.NATURE, settings.choose(RareMoment.RAINBOW).choose(Festivity.NEW_YEAR).rareMoment)
    }

    @Test
    fun `never stays never`() =
        assertEquals(
            RareMoment.NONE,
            settings
                .choose(RareMoment.NONE)
                .choose(SkyMode.NIGHT)
                .choose(WeatherMood.STORM)
                .rareMoment,
        )
}
