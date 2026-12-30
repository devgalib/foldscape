package app.foldscape.feature.studio

import app.foldscape.core.model.ClockStyle
import app.foldscape.core.model.Festivity
import app.foldscape.core.model.PaletteChoice
import app.foldscape.core.model.PowerProfile
import app.foldscape.core.model.RareMoment
import app.foldscape.core.model.SkyMode
import app.foldscape.core.model.WeatherMood
import app.foldscape.engine.theme.ThemeCollection

// User-facing names of model values. The model itself stays free of Android resources.

internal val PaletteChoice.title: Int
    get() =
        when (this) {
            PaletteChoice.SEASONAL -> R.string.palette_seasonal
            PaletteChoice.SPRING -> R.string.palette_spring
            PaletteChoice.SUMMER -> R.string.palette_summer
            PaletteChoice.MONSOON -> R.string.palette_monsoon
            PaletteChoice.AUTUMN -> R.string.palette_autumn
            PaletteChoice.WINTER -> R.string.palette_winter
            PaletteChoice.KRAFT -> R.string.palette_kraft
            PaletteChoice.MATERIAL -> R.string.palette_material
        }

internal val PaletteChoice.detail: Int
    get() =
        when (this) {
            PaletteChoice.SEASONAL -> R.string.palette_seasonal_note
            PaletteChoice.KRAFT -> R.string.palette_kraft_note
            PaletteChoice.MATERIAL -> R.string.palette_material_note
            else -> R.string.palette_fixed_note
        }

internal val WeatherMood.title: Int
    get() =
        when (this) {
            WeatherMood.SUNNY -> R.string.mood_sunny
            WeatherMood.CLOUDY -> R.string.mood_cloudy
            WeatherMood.OVERCAST -> R.string.mood_overcast
            WeatherMood.DRIZZLE -> R.string.mood_drizzle
            WeatherMood.MONSOON -> R.string.mood_monsoon
            WeatherMood.STORM -> R.string.mood_storm
            WeatherMood.SNOWFALL -> R.string.mood_snowfall
            WeatherMood.BLIZZARD -> R.string.mood_blizzard
            WeatherMood.MIST -> R.string.mood_mist
        }

internal val ThemeCollection.title: Int
    get() =
        when (this) {
            ThemeCollection.LANDSCAPES -> R.string.shelf_landscapes
            ThemeCollection.PLACES -> R.string.shelf_places
            ThemeCollection.STORIES -> R.string.shelf_stories
        }

internal val ThemeCollection.detail: Int
    get() =
        when (this) {
            ThemeCollection.LANDSCAPES -> R.string.shelf_landscapes_note
            ThemeCollection.PLACES -> R.string.shelf_places_note
            ThemeCollection.STORIES -> R.string.shelf_stories_note
        }

internal val SkyMode.title: Int
    get() =
        when (this) {
            SkyMode.LIVE -> R.string.sky_live
            SkyMode.DAWN -> R.string.sky_dawn
            SkyMode.DAY -> R.string.sky_day
            SkyMode.DUSK -> R.string.sky_dusk
            SkyMode.NIGHT -> R.string.sky_night
        }

internal val Festivity.title: Int
    get() =
        when (this) {
            Festivity.CALENDAR -> R.string.festivity_calendar
            Festivity.EID -> R.string.festivity_eid
            Festivity.NEW_YEAR -> R.string.festivity_new_year
            Festivity.NONE -> R.string.festivity_none
        }

internal val ClockStyle.title: Int
    get() =
        when (this) {
            ClockStyle.ROUNDED -> R.string.clock_rounded
            ClockStyle.LIGHT -> R.string.clock_light
            ClockStyle.SERIF -> R.string.clock_serif
            ClockStyle.CONDENSED -> R.string.clock_condensed
        }

internal val PowerProfile.title: Int
    get() =
        when (this) {
            PowerProfile.SAVER -> R.string.power_saver
            PowerProfile.BALANCED -> R.string.power_balanced
            PowerProfile.SMOOTH -> R.string.power_smooth
        }

internal val PowerProfile.detail: Int
    get() =
        when (this) {
            PowerProfile.SAVER -> R.string.power_saver_note
            PowerProfile.BALANCED -> R.string.power_balanced_note
            PowerProfile.SMOOTH -> R.string.power_smooth_note
        }

internal val RareMoment.title: Int
    get() =
        when (this) {
            RareMoment.NATURE -> R.string.rare_nature
            RareMoment.RAINBOW -> R.string.rare_rainbow
            RareMoment.AURORA -> R.string.rare_aurora
            RareMoment.FIREFLIES -> R.string.rare_fireflies
            RareMoment.NONE -> R.string.rare_none
        }

internal val RareMoment.detail: Int
    get() =
        when (this) {
            RareMoment.NATURE -> R.string.rare_nature_note
            RareMoment.RAINBOW -> R.string.rare_rainbow_note
            RareMoment.AURORA, RareMoment.FIREFLIES -> R.string.rare_night_note
            RareMoment.NONE -> R.string.rare_none_note
        }
