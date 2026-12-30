package app.foldscape.data.weather

import app.foldscape.core.model.Place
import app.foldscape.core.model.WeatherReport

/** Turns WMO weather codes and physical units into the 0..1 intensities a scene understands. */
internal object WeatherMapper {
    fun report(
        place: Place,
        temperature: Float,
        precipitationMm: Float,
        cloudCoverPercent: Float,
        code: Int,
        windKmh: Float,
        now: Long = System.currentTimeMillis(),
    ): WeatherReport =
        WeatherReport(
            fetchedAt = now,
            latitude = place.latitude,
            longitude = place.longitude,
            temperatureCelsius = temperature,
            clouds = (cloudCoverPercent / 100f).coerceIn(0f, 1f),
            rain = if (isRain(code)) intensity(code, precipitationMm) else 0f,
            snow = if (isSnow(code)) intensity(code, precipitationMm) else 0f,
            fog = if (code == 45 || code == 48) 0.75f else 0f,
            wind = (windKmh / 50f).coerceIn(0.05f, 1f),
            storm = code >= 95,
        )

    /** Drizzle, rain, freezing rain, showers and thunderstorms. */
    private fun isRain(code: Int) = code in 51..67 || code in 80..82 || code >= 95

    private fun isSnow(code: Int) = code in 71..77 || code == 85 || code == 86

    /** The code sets a floor, so light rain is visible even when the gauge reads zero. */
    private fun intensity(
        code: Int,
        millimetres: Float,
    ): Float {
        val floor =
            when (code) {
                51, 56, 61, 66, 71, 77, 80, 85 -> 0.3f
                53, 63, 73, 81 -> 0.55f
                else -> 0.85f
            }
        return maxOf(floor, millimetres / 6f).coerceAtMost(1f)
    }
}
