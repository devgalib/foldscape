package app.foldscape.wallpaper

import app.foldscape.core.model.RareMoment
import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.core.TAU
import app.foldscape.engine.core.smoothstep
import app.foldscape.themes.Season
import java.time.LocalDateTime
import kotlin.math.sin

/**
 * Decides when nature shows something special.
 *
 * Each needs the conditions it needs outdoors, and even then comes only on some days. The choice is
 * drawn from the date, so it is the same all evening and on every surface that shows the scene.
 */
internal object RareMoments {
    /** What the scene and the sky are like now. */
    class Conditions(
        val time: LocalDateTime,
        val season: Season,
        /** Degrees above the horizon. */
        val sun: Float,
        val clouds: Float,
        val rain: Float,
        val snow: Float,
        val wind: Float,
        /** Minutes since a proper shower ended, or infinity. */
        val sinceRain: Float,
        /** The land lies far enough north, or high enough, for northern lights to be believed. */
        val north: Boolean,
        /** There is grass for fireflies to rise from. */
        val meadow: Boolean,
    )

    /** How strongly [moment] is wanted now, 0..1. */
    fun strength(
        moment: RareMoment,
        wish: RareMoment,
        now: Conditions,
    ): Float =
        when (wish) {
            RareMoment.NONE -> 0f
            RareMoment.NATURE -> if (now.rain + now.snow > 0.1f) 0f else natural(moment, now)
            else -> if (wish == moment) 1f else 0f
        }

    private fun natural(
        moment: RareMoment,
        now: Conditions,
    ): Float =
        when (moment) {
            // The bow stands opposite a sun that is lower than 42 degrees.
            RareMoment.RAINBOW -> {
                val sunlit = smoothstep(1f, 6f, now.sun) * (1f - smoothstep(38f, 46f, now.sun)) * (1f - smoothstep(0.65f, 0.85f, now.clouds))
                sunlit * (1f - smoothstep(RAINBOW_MINUTES * 0.6f, RAINBOW_MINUTES, now.sinceRain))
            }

            RareMoment.AURORA -> {
                val dark = smoothstep(-8f, -14f, now.sun) * (1f - smoothstep(0.35f, 0.65f, now.clouds))
                val tonight = now.north && now.season == Season.WINTER && luck(now.time, salt = 1) < AURORA_CHANCE
                // It comes and goes in waves through the night.
                if (tonight) dark * smoothstep(-0.1f, 0.5f, sin(TAU * (now.time.toLocalTime().toSecondOfDay() / 60f) / AURORA_MINUTES)) else 0f
            }

            RareMoment.FIREFLIES -> {
                val warm = now.season == Season.SPRING || now.season == Season.SUMMER || now.season == Season.MONSOON
                val evening = now.time.hour in 17..23 && now.sun < 0f
                if (now.meadow && warm && evening && luck(now.time, salt = 2) < FIREFLY_CHANCE) {
                    smoothstep(-1f, -6f, now.sun) * (1f - smoothstep(0.45f, 0.7f, now.wind))
                } else {
                    0f
                }
            }

            else -> {
                0f
            }
        }

    /** The same number all night long: a night belongs to the day on which it began. */
    private fun luck(
        time: LocalDateTime,
        salt: Int,
    ): Float = SeededRandom((time.minusHours(12).toLocalDate().toEpochDay() * 37 + salt).toInt()).nextFloat()

    private const val RAINBOW_MINUTES = 14f
    private const val AURORA_MINUTES = 52f
    private const val AURORA_CHANCE = 0.34f
    private const val FIREFLY_CHANCE = 0.5f
}
