package app.foldscape.engine.core

/**
 * The state of the sky for one frame.
 *
 * Mutable and reused: it is written by the stage and read by the renderer on the same thread,
 * so a frame allocates nothing.
 */
class Atmosphere {
    /** 0 in full daylight, 1 in full night. */
    var night = 0f

    /** Strength of sunrise or sunset colour. */
    var glow = 0f

    /** True before solar noon, which separates pink dawns from orange dusks. */
    var morning = false

    /** Sun height: 0 at the horizon, 1 overhead, negative once it has set. */
    var sunHeight = 1f

    /** 0..1 across the sky from east to west. */
    var sunTravel = 0.5f
    var moonPhase = 0.5f

    var clouds = 0.3f
    var rain = 0f
    var snow = 0f
    var fog = 0f
    var wind = 0.3f

    /** Rare sights, each 0..1. */
    var rainbow = 0f
    var aurora = 0f
    var fireflies = 0f

    /** Snow lying on the ground. Trails [snow], so it settles and thaws. */
    var snowCover = 0f

    /** Brightness of the current lightning strike, normally 0. */
    var flash = 0f

    /** Where the last bolt came down, 0..1 across the screen. */
    var strikeX = 0.3f

    /** Water running off the hills. Trails [rain]: streams rise during a downpour and fade after it. */
    var runoff = 0f

    /** Fog, plus the grey veil that heavy rain and snow draw over the distance. */
    val veil: Float get() = clamp01(fog + 0.24f * rain * rain + 0.26f * snow * snow)

    /** How far the sky is closed. Rain and snow never fall from a clear one. */
    val ceiling: Float get() = smoothstep(0.5f, 0.92f, maxOf(clouds, minOf(1f, 0.62f + rain * 0.6f + snow * 0.5f) * smoothstep(0.02f, 0.2f, rain + snow)))

    /** Direct sunshine: full under a clear midday sky, gone under a closed one or at night. */
    val sunshine: Float get() = (1f - smoothstep(0.12f, 0.6f, clouds)) * (1f - night) * (1f - clamp01(rain + snow + fog))

    /**
     * Derives daylight from the real sun.
     *
     * @param elevation degrees above the horizon
     * @param dayProgress 0..1 with solar noon at 0.5
     */
    fun setSun(
        elevation: Float,
        dayProgress: Float,
    ) {
        night = 1f - smoothstep(-9f, 4f, elevation)
        glow = smoothstep(-9f, -0.5f, elevation) * (1f - smoothstep(4f, 17f, elevation))
        morning = dayProgress < 0.5f
        sunHeight = elevation / 60f
        sunTravel = clamp01((dayProgress - 0.22f) / 0.56f)
    }
}
