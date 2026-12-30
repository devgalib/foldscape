package app.foldscape.core.model

import kotlinx.serialization.Serializable

/** A scene with everything that was done to it, kept under a name. */
@Serializable
data class Look(
    /** Moment of saving in milliseconds, which is unique enough for things saved by hand. */
    val id: Long,
    val name: String,
    val settings: WallpaperSettings,
) {
    /**
     * Brings this look back.
     *
     * What belongs to the phone and not to the picture stays as it is: battery settings, and what
     * was changed in other scenes.
     */
    fun applyTo(current: WallpaperSettings): WallpaperSettings {
        val own = "${settings.themeId}/"

        fun <T> merge(
            now: Map<String, T>,
            saved: Map<String, T>,
        ) = now.filterKeys { !it.startsWith(own) } + saved
        return settings.copy(
            dailyScene = false,
            controls = merge(current.controls, settings.controls),
            colors = merge(current.colors, settings.colors),
            power = current.power,
            motion = settings.motion.copy(rest = current.motion.rest),
        )
    }

    /** Whether [current] shows exactly this look. */
    fun isShownBy(current: WallpaperSettings): Boolean = applyTo(current) == current

    companion object {
        /** Keeps [settings] as they are, without what belongs to other scenes. */
        fun of(
            id: Long,
            name: String,
            settings: WallpaperSettings,
        ): Look {
            val own = "${settings.themeId}/"
            return Look(
                id,
                name.trim(),
                settings.copy(
                    dailyScene = false,
                    controls = settings.controls.filterKeys { it.startsWith(own) },
                    colors = settings.colors.filterKeys { it.startsWith(own) },
                ),
            )
        }
    }
}
