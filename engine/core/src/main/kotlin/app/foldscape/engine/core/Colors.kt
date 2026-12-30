package app.foldscape.engine.core

import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** Packed 0xAARRGGBB colour helpers. Kept as plain ints so palettes are flat arrays. */
object Colors {
    fun red(color: Int): Float = (color shr 16 and 0xFF) / 255f

    fun green(color: Int): Float = (color shr 8 and 0xFF) / 255f

    fun blue(color: Int): Float = (color and 0xFF) / 255f

    fun rgb(
        r: Float,
        g: Float,
        b: Float,
    ): Int = (0xFF shl 24) or (channel(r) shl 16) or (channel(g) shl 8) or channel(b)

    fun mix(
        from: Int,
        to: Int,
        t: Float,
    ): Int = rgb(lerp(red(from), red(to), t), lerp(green(from), green(to), t), lerp(blue(from), blue(to), t))

    private fun channel(value: Float) = (min(1f, max(0f, value)) * 255f).roundToInt()
}

/**
 * Perceptual lightness, chroma and hue (OKLCH).
 *
 * Recolouring in this space keeps the light-to-dark steps between paper layers intact, which is
 * what makes a monochrome palette still read as depth.
 */
class Oklch(
    val lightness: Float,
    val chroma: Float,
    val hue: Float,
) {
    fun toRgb(): Int {
        val a = chroma * cos(hue)
        val b = chroma * sin(hue)
        val l = (lightness + 0.3963377774f * a + 0.2158037573f * b).pow(3)
        val m = (lightness - 0.1055613458f * a - 0.0638541728f * b).pow(3)
        val s = (lightness - 0.0894841775f * a - 1.2914855480f * b).pow(3)
        return Colors.rgb(
            encode(4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s),
            encode(-1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s),
            encode(-0.0041960863f * l - 0.7034186147f * m + 1.7076147010f * s),
        )
    }

    companion object {
        fun from(color: Int): Oklch {
            val r = decode(Colors.red(color))
            val g = decode(Colors.green(color))
            val b = decode(Colors.blue(color))
            val l = cbrt(0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * b)
            val m = cbrt(0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * b)
            val s = cbrt(0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * b)
            val labA = 1.9779984951f * l - 2.4285922050f * m + 0.4505937099f * s
            val labB = 0.0259040371f * l + 0.7827717662f * m - 0.8086757660f * s
            return Oklch(
                lightness = 0.2104542553f * l + 0.7936177850f * m - 0.0040720468f * s,
                chroma = hypot(labA, labB),
                hue = atan2(labB, labA),
            )
        }

        private fun decode(c: Float) = if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)

        private fun encode(c: Float) = if (c <= 0.0031308f) 12.92f * max(c, 0f) else 1.055f * c.pow(1f / 2.4f) - 0.055f
    }
}
