package app.foldscape.engine.paper.render

import app.foldscape.engine.core.Atmosphere
import app.foldscape.engine.core.Colors
import app.foldscape.engine.core.clamp01
import app.foldscape.engine.core.lerp
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.Palette
import app.foldscape.engine.paper.SkyColors
import kotlin.math.abs

/**
 * Lights a [Palette] for the current [Atmosphere].
 *
 * All colour grading happens here, on the CPU, for a few dozen inks. Doing the same work in the
 * fragment shader would repeat it for a million pixels per frame.
 */
class InkTable {
    /** RGBA per ink, ready for `glUniform4fv`. */
    val inks = FloatArray(Ink.COUNT * 4) { 1f }
    val skyTop = FloatArray(3)
    val skyMiddle = FloatArray(3)
    val skyLow = FloatArray(3)
    val halo = FloatArray(3)

    /** Colour that distant layers and fog dissolve into. */
    val haze = FloatArray(3)

    private val mood = FloatArray(MOOD_SIZE) { Float.NaN }
    private var gradedPalette: Palette? = null
    private val scratch = FloatArray(3)

    /** @return true when colours changed and must be uploaded again. */
    fun update(
        palette: Palette,
        air: Atmosphere,
    ): Boolean {
        if (!moodChanged(palette, air)) return false
        gradeSky(palette, air)
        for (ink in Ink.entries) gradeInk(ink, palette[ink], air)
        haze.copyInto(inks, Ink.MIST.ordinal * 4)
        return true
    }

    fun invalidate() {
        gradedPalette = null
    }

    private fun gradeSky(
        palette: Palette,
        air: Atmosphere,
    ) {
        val twilight = if (air.morning) palette.dawn else palette.dusk
        blendSky(skyTop, palette, twilight, air, SkyColors::top)
        blendSky(skyMiddle, palette, twilight, air, SkyColors::middle)
        blendSky(skyLow, palette, twilight, air, SkyColors::low)
        blendSky(halo, palette, twilight, air, SkyColors::halo)
        for (i in 0 until 3) haze[i] = lerp(skyLow[i], skyMiddle[i], 0.35f)
    }

    private inline fun blendSky(
        out: FloatArray,
        palette: Palette,
        twilight: SkyColors,
        air: Atmosphere,
        pick: (SkyColors) -> Int,
    ) {
        load(out, pick(palette.day))
        blend(out, pick(palette.night), air.night)
        blend(out, pick(twilight), air.glow * 0.92f)
        overcast(out, clamp01(gloom(air) * 0.5f + air.rain * 0.3f + air.snow * 0.15f + air.fog * 0.3f))
        // What shows between low clouds is more cloud, not blue.
        val luma = out[0] * 0.3f + out[1] * 0.59f + out[2] * 0.11f
        for (i in 0 until 3) out[i] = lerp(out[i], luma, air.ceiling * 0.45f)
        flash(out, air.flash * 0.6f)
    }

    private fun gradeInk(
        ink: Ink,
        color: Int,
        air: Atmosphere,
    ) {
        load(scratch, color)
        when (ink.role) {
            Ink.Role.SURFACE -> {
                settle(scratch, air.snowCover * ink.snow)
                ambient(scratch, air)
            }

            Ink.Role.LUMINOUS -> {
                Unit
            }

            Ink.Role.WINDOW -> {
                ambient(scratch, air)
                blendRgb(scratch, 1f, 0.80f, 0.42f, lampLevel(air))
            }

            Ink.Role.LIGHT -> {
                val level = lampLevel(air)
                for (i in 0 until 3) scratch[i] *= level
            }
        }
        val base = ink.ordinal * 4
        for (i in 0 until 3) inks[base + i] = clamp01(scratch[i])
    }

    /** Scattered clouds leave the light alone. Only a closed sky dims it. */
    private fun gloom(air: Atmosphere) = clamp01((air.clouds - 0.4f) / 0.6f)

    /** Lamps come on a little before full darkness, and in heavy weather. */
    private fun lampLevel(air: Atmosphere) = clamp01((air.night - 0.35f) * 2.2f + (air.rain + air.fog) * 0.15f)

    private fun ambient(
        c: FloatArray,
        air: Atmosphere,
    ) {
        overcast(c, clamp01(gloom(air) * 0.24f + air.rain * 0.26f + air.fog * 0.2f))
        // Direct sun deepens colours a little and warms them.
        val sun = air.sunshine
        if (sun > 0f) {
            val grey = c[0] * 0.3f + c[1] * 0.59f + c[2] * 0.11f
            for (i in 0 until 3) c[i] = (grey + (c[i] - grey) * (1f + 0.16f * sun)) * (1f + SUNLIGHT[i] * sun)
        }
        val warm = air.glow * (1f - air.night * 0.5f)
        c[0] *= lerp(1f, 1.06f, warm)
        c[1] *= lerp(1f, 0.86f, warm)
        c[2] *= lerp(1f, 0.78f, warm)
        val luma = c[0] * 0.3f + c[1] * 0.59f + c[2] * 0.11f
        for (i in 0 until 3) {
            val muted = lerp(c[i], luma, 0.12f)
            c[i] = lerp(c[i], muted * NIGHT_LIGHT[i] + NIGHT_LIFT[i], air.night)
        }
        flash(c, air.flash * 0.45f)
    }

    private fun overcast(
        c: FloatArray,
        amount: Float,
    ) {
        val luma = c[0] * 0.3f + c[1] * 0.59f + c[2] * 0.11f
        for (i in 0 until 3) c[i] = lerp(c[i], luma, amount * 0.5f) * (1f - amount * 0.3f)
    }

    private fun settle(
        c: FloatArray,
        amount: Float,
    ) = blendRgb(c, 0.92f, 0.95f, 0.99f, amount)

    private fun flash(
        c: FloatArray,
        amount: Float,
    ) = blendRgb(c, 0.86f, 0.90f, 1f, amount)

    private fun load(
        out: FloatArray,
        color: Int,
    ) {
        out[0] = Colors.red(color)
        out[1] = Colors.green(color)
        out[2] = Colors.blue(color)
    }

    private fun blend(
        out: FloatArray,
        color: Int,
        t: Float,
    ) = blendRgb(out, Colors.red(color), Colors.green(color), Colors.blue(color), t)

    private fun blendRgb(
        out: FloatArray,
        r: Float,
        g: Float,
        b: Float,
        t: Float,
    ) {
        out[0] = lerp(out[0], r, t)
        out[1] = lerp(out[1], g, t)
        out[2] = lerp(out[2], b, t)
    }

    /** Skips regrading while the light has moved by less than an eye could see. */
    private fun moodChanged(
        palette: Palette,
        air: Atmosphere,
    ): Boolean {
        val changed =
            palette !== gradedPalette || moved(0, air.night) || moved(1, air.glow) || moved(2, air.clouds) ||
                moved(3, air.rain) || moved(4, air.snow) || moved(5, air.fog) || moved(6, air.snowCover) ||
                moved(7, air.flash) || moved(8, if (air.morning) 1f else 0f)
        if (!changed) return false
        gradedPalette = palette
        mood[0] = air.night
        mood[1] = air.glow
        mood[2] = air.clouds
        mood[3] = air.rain
        mood[4] = air.snow
        mood[5] = air.fog
        mood[6] = air.snowCover
        mood[7] = air.flash
        mood[8] = if (air.morning) 1f else 0f
        return true
    }

    private fun moved(
        index: Int,
        value: Float,
    ) = !(abs(mood[index] - value) < 0.002f)

    private companion object {
        const val MOOD_SIZE = 9

        /** What a clear sky adds to each channel. */
        val SUNLIGHT = floatArrayOf(0.075f, 0.05f, 0.005f)

        /** Moonlight multiplies surfaces by this... */
        val NIGHT_LIGHT = floatArrayOf(0.23f, 0.33f, 0.44f)

        /** ...and lifts the darkest ones, so silhouettes never merge into black. */
        val NIGHT_LIFT = floatArrayOf(0.012f, 0.028f, 0.062f)
    }
}
