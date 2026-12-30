package app.foldscape.core.astro

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Position of the sun, from the low-precision formulae of the Astronomical Almanac.
 *
 * Good to about 0.01 degrees between 1950 and 2050, far beyond what a painted sky needs, and
 * it runs offline: day and night never depend on a network or a background job.
 */
object SolarCalculator {
    private const val J2000_EPOCH_MILLIS = 946_728_000_000.0
    private const val MILLIS_PER_DAY = 86_400_000.0
    private const val RAD = PI / 180.0

    /** Elevation of the sun above the horizon, in degrees. Negative below it. */
    fun elevation(
        epochMillis: Long,
        latitude: Double,
        longitude: Double,
    ): Double {
        val sun = equatorial(epochMillis)
        val lat = latitude * RAD
        val hour = hourAngle(epochMillis, longitude, sun.rightAscension)
        return asin(sin(lat) * sin(sun.declination) + cos(lat) * cos(sun.declination) * cos(hour)) / RAD
    }

    /**
     * Progress through the solar day in 0..1, where 0.5 is solar noon.
     *
     * Values below 0.5 are morning, which is how callers tell dawn from dusk.
     */
    fun dayProgress(
        epochMillis: Long,
        longitude: Double,
    ): Double {
        val hour = hourAngle(epochMillis, longitude, equatorial(epochMillis).rightAscension)
        return wrap01(hour / (2 * PI) + 0.5)
    }

    private fun equatorial(epochMillis: Long): Equatorial {
        val days = (epochMillis - J2000_EPOCH_MILLIS) / MILLIS_PER_DAY
        val meanLongitude = 280.460 + 0.9856474 * days
        val meanAnomaly = (357.528 + 0.9856003 * days) * RAD
        val eclipticLongitude = (meanLongitude + 1.915 * sin(meanAnomaly) + 0.020 * sin(2 * meanAnomaly)) * RAD
        val obliquity = (23.439 - 0.0000004 * days) * RAD
        return Equatorial(
            rightAscension = atan2(cos(obliquity) * sin(eclipticLongitude), cos(eclipticLongitude)),
            declination = asin(sin(obliquity) * sin(eclipticLongitude)),
        )
    }

    private fun hourAngle(
        epochMillis: Long,
        longitude: Double,
        rightAscension: Double,
    ): Double {
        val days = (epochMillis - J2000_EPOCH_MILLIS) / MILLIS_PER_DAY
        val siderealDegrees = 280.46061837 + 360.98564736629 * days + longitude
        return siderealDegrees * RAD - rightAscension
    }

    private fun wrap01(value: Double) = value - floor(value)

    private class Equatorial(
        val rightAscension: Double,
        val declination: Double,
    )
}
