package app.foldscape.wallpaper

import app.foldscape.core.astro.MoonPhase
import app.foldscape.core.astro.SolarCalculator
import app.foldscape.core.model.PaletteChoice
import app.foldscape.core.model.Place
import app.foldscape.core.model.RareMoment
import app.foldscape.core.model.SkyMode
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.core.model.WeatherReport
import app.foldscape.engine.core.Atmosphere
import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.core.approach
import app.foldscape.engine.theme.ThemeManifest
import app.foldscape.themes.Season
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone
import kotlin.math.abs

/**
 * Steers an [Atmosphere] towards what the clock, the weather and the settings ask for.
 *
 * Targets may jump, for example when a setting changes. What the renderer sees always glides.
 */
class SkyDirector(
    private val air: Atmosphere,
) {
    private var elevation = 40f
    private var progress = 0.45f
    private var elevationTarget = 40f
    private var progressTarget = 0.45f

    private var clouds = 0.3f
    private var rain = 0f
    private var snow = 0f
    private var fog = 0f
    private var wind = 0.3f
    private var storm = false
    private var rainbow = 0f
    private var aurora = 0f
    private var fireflies = 0f
    private var lastShower = NEVER
    private var settled = false
    private var posing = false

    /** Shows the next frame as it should be, without gliding there. For still pictures. */
    fun settle() {
        settled = false
        posing = true
    }

    private val random = SeededRandom(31)
    private var nextStrike = 3f

    /** What the weather makes of the calendar: a downpour turns land lush, and snow means winter anywhere. */
    fun seasonUnder(calendar: Season): Season =
        when {
            snow > 0.3f -> Season.WINTER
            rain > 0.55f -> Season.MONSOON
            else -> calendar
        }

    /** True while the light or the weather is visibly changing. */
    var isSweeping = false
        private set

    /** Lightning is in the air. That counts as sweeping too. */
    val isFlashing: Boolean get() = air.flash > 0.02f

    /** Recomputes targets. Cheap, but once a second is plenty. */
    fun aim(
        settings: WallpaperSettings,
        report: WeatherReport?,
        now: Long,
        turned: Boolean,
        theme: ThemeManifest? = null,
    ) {
        aimSun(settings, now, turned)
        val weather = settings.weather
        val live = report?.takeIf { weather.live && weather.place != null }
        clouds = live?.clouds ?: weather.clouds
        rain = live?.rain ?: weather.rain
        snow = live?.snow ?: weather.snow
        fog = live?.fog ?: weather.fog
        storm = live?.storm ?: weather.storm
        wind = live?.wind ?: (0.26f + 0.3f * rain + if (storm) 0.25f else 0f)
        air.moonPhase = MoonPhase.at(now).toFloat()
        aimMoments(settings, now, theme)
    }

    private fun aimMoments(
        settings: WallpaperSettings,
        now: Long,
        theme: ThemeManifest?,
    ) {
        if (rain > SHOWER) lastShower = now
        val season =
            when (settings.palette) {
                PaletteChoice.SPRING -> Season.SPRING
                PaletteChoice.SUMMER -> Season.SUMMER
                PaletteChoice.MONSOON -> Season.MONSOON
                PaletteChoice.AUTUMN -> Season.AUTUMN
                PaletteChoice.WINTER -> Season.WINTER
                else -> season(now, settings.weather.place)
            }
        val conditions =
            RareMoments.Conditions(
                time = LocalDateTime.ofInstant(Instant.ofEpochMilli(now), ZoneId.systemDefault()),
                season = season,
                sun = elevationTarget,
                clouds = clouds,
                rain = rain,
                snow = snow,
                wind = wind,
                sinceRain = if (lastShower == NEVER) Float.POSITIVE_INFINITY else (now - lastShower) / 60_000f,
                north = theme?.aurora == true,
                meadow = theme?.fireflies == true,
            )
        rainbow = RareMoments.strength(RareMoment.RAINBOW, settings.rareMoment, conditions)
        aurora = RareMoments.strength(RareMoment.AURORA, settings.rareMoment, conditions)
        fireflies = RareMoments.strength(RareMoment.FIREFLIES, settings.rareMoment, conditions)
    }

    fun advance(dt: Float) {
        if (!settled) {
            // The first frame shows the truth instead of animating towards it.
            settled = true
            elevation = elevationTarget
            progress = progressTarget
            air.clouds = clouds
            air.rain = rain
            air.snow = snow
            air.fog = fog
            air.wind = wind
            air.snowCover = coverFor(snow)
            air.runoff = rain
            air.rainbow = rainbow
            air.aurora = aurora
            air.fireflies = fireflies
        }
        air.rainbow = approach(air.rainbow, rainbow, 2.5f, dt)
        air.aurora = approach(air.aurora, aurora, 2.5f, dt)
        air.fireflies = approach(air.fireflies, fireflies, 2.5f, dt)
        elevation = approach(elevation, elevationTarget, 0.55f, dt)
        progress = approach(progress, progressTarget, 0.55f, dt)
        air.setSun(elevation, progress)
        air.clouds = approach(air.clouds, clouds, 0.7f, dt)
        air.rain = approach(air.rain, rain, 0.7f, dt)
        air.snow = approach(air.snow, snow, 0.7f, dt)
        air.fog = approach(air.fog, fog, 0.7f, dt)
        air.wind = approach(air.wind, wind, 1.5f, dt)
        air.snowCover = approach(air.snowCover, coverFor(snow), 2.5f, dt)
        air.runoff = approach(air.runoff, rain, if (rain > air.runoff) 2f else 6f, dt)
        strike(dt)
        // A still of a storm catches it at its best moment.
        if (posing && storm) air.flash = 0.6f
        isSweeping =
            abs(elevation - elevationTarget) > 0.4f || abs(air.clouds - clouds) > 0.02f ||
            abs(air.rain - rain) > 0.02f || abs(air.snow - snow) > 0.02f || abs(air.fog - fog) > 0.02f ||
            air.flash > 0.02f
    }

    private fun aimSun(
        settings: WallpaperSettings,
        now: Long,
        turned: Boolean,
    ) {
        when (settings.sky) {
            SkyMode.LIVE -> {
                val place = settings.weather.place ?: estimatedPlace()
                elevationTarget = SolarCalculator.elevation(now, place.latitude, place.longitude).toFloat()
                progressTarget = SolarCalculator.dayProgress(now, place.longitude).toFloat()
            }

            SkyMode.DAWN -> {
                pin(1.5f, 0.27f)
            }

            SkyMode.DAY -> {
                pin(46f, 0.42f)
            }

            SkyMode.DUSK -> {
                pin(0.5f, 0.745f)
            }

            SkyMode.NIGHT -> {
                pin(-30f, 0.9f)
            }
        }
        if (turned) {
            if (elevationTarget > 0f) {
                pin(-30f, 0.9f)
            } else {
                pin(46f, 0.42f)
            }
        }
    }

    private fun pin(
        elevation: Float,
        progress: Float,
    ) {
        elevationTarget = elevation
        progressTarget = progress
    }

    private fun coverFor(snow: Float) = if (snow > 0.05f) 0.35f + 0.65f * snow else 0f

    /** Lightning: a sharp flash and a weaker echo, at irregular intervals. */
    private fun strike(dt: Float) {
        air.flash = approach(air.flash, 0f, 0.09f, dt)
        if (!storm) return
        nextStrike -= dt
        if (nextStrike <= 0f) {
            val echo = air.flash > 0.04f
            air.flash = if (echo) 0.6f else 1f
            if (!echo) air.strikeX = random.range(0.12f, 0.88f)
            nextStrike = if (!echo && random.nextFloat() < 0.55f) 0.16f else random.range(4f, 11f)
        }
    }

    companion object {
        private const val NEVER = Long.MIN_VALUE

        /** Rain from which a rainbow is worth waiting for. */
        private const val SHOWER = 0.15f

        /**
         * Without a location, the time zone still says roughly where the sun is. A mid-northern
         * latitude keeps sunrise and sunset within an hour or so of the truth for most people.
         */
        fun estimatedPlace(): Place = Place("", latitude = 24.0, longitude = TimeZone.getDefault().rawOffset / 3_600_000.0 * 15.0)

        fun season(
            now: Long,
            place: Place?,
        ): Season {
            val month = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).monthValue
            val here = place ?: estimatedPlace()
            if (month in 6..9 && isMonsoonLand(here)) return Season.MONSOON
            val latitude = here.latitude
            val southern = latitude < 0.0
            return when ((month + if (southern) 6 else 0) % 12) {
                3, 4, 5 -> Season.SPRING
                6, 7, 8 -> Season.SUMMER
                9, 10, 11 -> Season.AUTUMN
                else -> Season.WINTER
            }
        }

        /** Roughly where the south-west monsoon brings the summer rain: from Pakistan to the Philippines. */
        private fun isMonsoonLand(place: Place) = place.latitude in 6.0..29.0 && place.longitude in 68.0..122.0
    }
}
