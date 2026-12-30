package app.foldscape.core.model

import kotlinx.serialization.Serializable

/**
 * Everything the user can change, as one immutable snapshot.
 *
 * Every property has a default so files written by older versions keep loading.
 */
@Serializable
data class WallpaperSettings(
    val themeId: String = DEFAULT_THEME_ID,
    /** Every day brings another scene. [themeId] waits until this is off again. */
    val dailyScene: Boolean = false,
    val palette: PaletteChoice = PaletteChoice.SEASONAL,
    val sky: SkyMode = SkyMode.LIVE,
    val weather: WeatherSettings = WeatherSettings(),
    val festivity: Festivity = Festivity.CALENDAR,
    /** Now and then one crosses a clear night. */
    val shootingStars: Boolean = true,
    val rareMoment: RareMoment = RareMoment.NATURE,
    val clock: ClockSettings = ClockSettings(),
    val motion: MotionSettings = MotionSettings(),
    val paper: PaperSettings = PaperSettings(),
    val power: PowerProfile = PowerProfile.BALANCED,
    /**
     * Values the user moved away from a theme's defaults, keyed by [controlKey].
     *
     * Only overrides are stored. A theme can therefore retune its defaults, or add and
     * remove controls, without a data migration.
     */
    val controls: Map<String, Float> = emptyMap(),
    /** Colours chosen in place of those a film was drawn in, as RGB, keyed like [controls]. */
    val colors: Map<String, Int> = emptyMap(),
) {
    companion object {
        const val DEFAULT_THEME_ID = "valley"

        /** Stable storage key of one control, for example `valley/cars/speed`. */
        fun controlKey(
            themeId: String,
            actorId: String,
            controlId: String,
        ): String = "$themeId/$actorId/$controlId"
    }
}

/** Colour story applied to a theme. */
@Serializable
enum class PaletteChoice { SEASONAL, SPRING, SUMMER, MONSOON, AUTUMN, WINTER, KRAFT, MATERIAL }

/** [LIVE] follows the real sun; every other value pins the sky to one moment. */
@Serializable
enum class SkyMode { LIVE, DAWN, DAY, DUSK, NIGHT }

/** What the sky shows once in a while. [NATURE] waits for the right evening; the others show it now, or never. */
@Serializable
enum class RareMoment { NATURE, RAINBOW, AURORA, FIREFLIES, NONE }

/** Decoration for feast days. [CALENDAR] puts it up on the day; the others keep it up, or never do. */
@Serializable
enum class Festivity { CALENDAR, EID, NEW_YEAR, NONE }

@Serializable
data class WeatherSettings(
    /** When true the sky mirrors [place]. When false the manual values below are used. */
    val live: Boolean = false,
    val place: Place? = null,
    val clouds: Float = 0.3f,
    val rain: Float = 0f,
    val snow: Float = 0f,
    val fog: Float = 0f,
    val storm: Boolean = false,
)

/** A location used for weather and for sunrise and sunset. */
@Serializable
data class Place(
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

@Serializable
data class ClockSettings(
    val enabled: Boolean = false,
    val style: ClockStyle = ClockStyle.ROUNDED,
    val showDate: Boolean = true,
    val hideOnLockScreen: Boolean = true,
    /** Fades out while the launcher shows any page but its first. */
    val mainPageOnly: Boolean = true,
    /** Vertical position as a fraction of the screen, measured from the bottom. */
    val position: Float = 0.7f,
    val scale: Float = 1f,
)

@Serializable
enum class ClockStyle { ROUNDED, LIGHT, SERIF, CONDENSED }

@Serializable
data class MotionSettings(
    /** Multiplies every ambient animation: wind, water, clouds and actors. */
    val speed: Float = 1f,
    /** How far layers separate when the home screen is swiped. */
    val parallax: Float = 1f,
    /** How far layers separate when the phone is tilted. Zero leaves the sensor off. */
    val tilt: Float = 1f,
    /** Slow sideways travel through the landscape. Zero holds the scene still. */
    val drift: Float = 0.5f,
    /** Layers rise like a pop-up book when the screen turns on. */
    val unfoldOnWake: Boolean = true,
    /** Tapping empty space sweeps the sky between day and night. */
    val tapToTurnTime: Boolean = false,
    /** The scene comes to a stop when nobody has touched the screen for a while, and then costs nothing. */
    val rest: Boolean = false,
)

@Serializable
data class PaperSettings(
    val grain: Float = 0.45f,
    val shadow: Float = 0.7f,
)

/** The trade-off between smoothness and battery. */
@Serializable
enum class PowerProfile { SAVER, BALANCED, SMOOTH }
