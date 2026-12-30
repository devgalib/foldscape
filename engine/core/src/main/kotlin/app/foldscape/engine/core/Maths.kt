package app.foldscape.engine.core

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow

const val TAU: Float = (2.0 * PI).toFloat()

fun clamp01(value: Float): Float =
    if (value < 0f) {
        0f
    } else if (value > 1f) {
        1f
    } else {
        value
    }

fun lerp(
    from: Float,
    to: Float,
    t: Float,
): Float = from + (to - from) * t

/** Hermite step: 0 at [edge0], 1 at [edge1], flat at both ends. */
fun smoothstep(
    edge0: Float,
    edge1: Float,
    value: Float,
): Float {
    val t = clamp01((value - edge0) / (edge1 - edge0))
    return t * t * (3f - 2f * t)
}

/** Floored modulo: always in `0 until size`, including for negative [value]. */
fun wrap(
    value: Float,
    size: Float,
): Float {
    val wrapped = value - floor(value / size) * size
    // Rounding can land exactly on `size` for tiny negative inputs.
    return if (wrapped >= size) 0f else wrapped
}

/** Exponential approach to [target] that behaves the same at any frame rate. */
fun approach(
    current: Float,
    target: Float,
    halfLifeSeconds: Float,
    dt: Float,
): Float = target + (current - target) * exp(-0.6931472f * dt / halfLifeSeconds)

/** Overshoots slightly before settling, like card stock springing upright. */
fun easeOutBack(t: Float): Float {
    val overshoot = 1.25f
    val p = clamp01(t) - 1f
    return 1f + (overshoot + 1f) * p.pow(3) + overshoot * p.pow(2)
}

/**
 * Small, fast, seedable generator (SplitMix-style).
 *
 * Scatter placement must be identical on every device and every launch, so it cannot depend on
 * a platform random source.
 */
class SeededRandom(
    seed: Int,
) {
    private var state = seed * -0x61c88647

    fun nextFloat(): Float {
        state += -0x61c88647
        var z = state
        z = (z xor (z ushr 16)) * 0x21f0aaad
        z = (z xor (z ushr 15)) * 0x735a2d97
        z = z xor (z ushr 15)
        return (z ushr 8) / 16_777_216f
    }

    fun range(
        from: Float,
        to: Float,
    ): Float = lerp(from, to, nextFloat())

    fun index(size: Int): Int = (nextFloat() * size).toInt().coerceAtMost(size - 1)
}
