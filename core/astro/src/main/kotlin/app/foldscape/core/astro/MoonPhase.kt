package app.foldscape.core.astro

import kotlin.math.floor

/** Age of the moon from the mean synodic month. Accurate to within a few hours. */
object MoonPhase {
    /** New moon of 6 January 2000, 18:14 UTC. */
    private const val REFERENCE_NEW_MOON_MILLIS = 947_182_440_000.0
    private const val SYNODIC_MONTH_MILLIS = 29.530588853 * 86_400_000.0

    /** Phase in 0..1: 0 is new, 0.25 first quarter, 0.5 full, 0.75 last quarter. */
    fun at(epochMillis: Long): Double {
        val cycles = (epochMillis - REFERENCE_NEW_MOON_MILLIS) / SYNODIC_MONTH_MILLIS
        return cycles - floor(cycles)
    }
}
