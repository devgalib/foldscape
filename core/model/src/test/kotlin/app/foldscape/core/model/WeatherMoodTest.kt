package app.foldscape.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherMoodTest {
    private val home = Place("Home", 23.8, 90.4)

    @Test
    fun `every mood recognises itself and keeps the chosen place`() {
        for (mood in WeatherMood.entries) {
            val weather = mood.applyTo(WeatherSettings(live = true, place = home))
            assertEquals(mood, WeatherMood.of(weather))
            assertEquals(home, weather.place)
            assertFalse(weather.live)
        }
    }

    @Test
    fun `live or adjusted weather has no mood`() {
        val monsoon = WeatherMood.MONSOON.applyTo(WeatherSettings())
        assertNull(WeatherMood.of(monsoon.copy(live = true)))
        assertNull(WeatherMood.of(monsoon.copy(rain = 0.5f)))
    }
}
