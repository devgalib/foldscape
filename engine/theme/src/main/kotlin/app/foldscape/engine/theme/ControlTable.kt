package app.foldscape.engine.theme

import app.foldscape.core.model.WallpaperSettings

/**
 * All controls of a theme, flattened into one float array.
 *
 * Settings are string-keyed so that they are stable on disk. Reading them that way sixty times a
 * second would hash strings and box floats, so each control gets a fixed slot when the theme
 * loads. Actors keep their slot numbers and a frame reads plain array elements.
 */
class ControlTable(
    private val theme: ThemeManifest,
) {
    private val values: FloatArray
    private val slots = HashMap<String, Int>()

    init {
        val defaults = ArrayList<Float>()
        for (actor in theme.actors) {
            for (control in actor.controls) {
                slots[slotKey(actor.id, control.id)] = defaults.size
                defaults += control.default
            }
        }
        values = defaults.toFloatArray()
    }

    /** Slot of a control, or [MISSING] when the actor does not expose it. Call while loading. */
    fun slot(
        actorId: String,
        control: ControlId,
    ): Int = slots[slotKey(actorId, control)] ?: MISSING

    /** Current value of [slot], or [fallback] for [MISSING]. Safe to call every frame. */
    fun read(
        slot: Int,
        fallback: Float,
    ): Float = if (slot == MISSING) fallback else values[slot]

    /** Applies the user's overrides, clamped so a stale file cannot push an actor out of range. */
    fun apply(overrides: Map<String, Float>) {
        var slot = 0
        for (actor in theme.actors) {
            for (control in actor.controls) {
                val key = WallpaperSettings.controlKey(theme.id, actor.id, control.id.key)
                values[slot++] = (overrides[key] ?: control.default).coerceIn(control.min, control.max)
            }
        }
    }

    private fun slotKey(
        actorId: String,
        control: ControlId,
    ) = "$actorId/${control.key}"

    companion object {
        const val MISSING = -1
    }
}
