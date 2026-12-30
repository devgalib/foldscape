package app.foldscape.core.model

import kotlin.math.abs

/**
 * Ready-made skies.
 *
 * A mood is only a name for a set of [WeatherSettings] values. Nothing else is stored, so the
 * sliders and the moods can never disagree.
 */
enum class WeatherMood(
    val clouds: Float,
    val rain: Float = 0f,
    val snow: Float = 0f,
    val fog: Float = 0f,
    val storm: Boolean = false,
) {
    SUNNY(clouds = 0.08f),
    CLOUDY(clouds = 0.62f),
    OVERCAST(clouds = 0.95f, fog = 0.08f),
    DRIZZLE(clouds = 0.78f, rain = 0.3f, fog = 0.06f),
    MONSOON(clouds = 1f, rain = 1f, fog = 0.14f),
    STORM(clouds = 1f, rain = 0.85f, storm = true),
    SNOWFALL(clouds = 0.72f, snow = 0.55f),
    BLIZZARD(clouds = 1f, snow = 1f, fog = 0.34f),
    MIST(clouds = 0.5f, fog = 0.72f),
    ;

    fun applyTo(weather: WeatherSettings): WeatherSettings = weather.copy(live = false, clouds = clouds, rain = rain, snow = snow, fog = fog, storm = storm)

    companion object {
        /** The mood [weather] shows, or null while it is live or has been adjusted by hand. */
        fun of(weather: WeatherSettings): WeatherMood? =
            entries.firstOrNull {
                !weather.live && it.storm == weather.storm && near(it.clouds, weather.clouds) && near(it.rain, weather.rain) &&
                    near(it.snow, weather.snow) && near(it.fog, weather.fog)
            }

        private fun near(
            a: Float,
            b: Float,
        ) = abs(a - b) < 0.005f
    }
}
