package app.foldscape.engine.theme

import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.core.TAU
import app.foldscape.engine.core.smoothstep
import app.foldscape.engine.core.wrap
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/** Evaluates the crest line of a [RidgeSpec]. Every shape repeats exactly after one period. */
class RidgeProfile(
    private val spec: RidgeSpec,
    private val period: Float,
) {
    private val random = SeededRandom(spec.seed)
    private val phases = FloatArray(4) { random.nextFloat() * TAU }
    private val rubble = FloatArray(maxOf(2, spec.waves) * 2 * JAGGED_DETAIL) { random.range(-1f, 1f) }
    private val steps = FloatArray(maxOf(2, spec.waves) * 2) { random.nextFloat() }

    fun heightAt(x: Float): Float {
        val t = wrap(x, period) / period
        return spec.base + spec.height *
            when (spec.shape) {
                RidgeShape.FLAT -> 0f
                RidgeShape.HILLS -> hills(t)
                RidgeShape.JAGGED -> jagged(t)
                RidgeShape.MESA -> mesa(t)
                RidgeShape.SCALLOP -> scallop(t)
            }
    }

    /** Three octaves of sine, normalised to roughly -1..1. */
    private fun hills(t: Float): Float {
        val a = sin(TAU * spec.waves * t + phases[0])
        val b = sin(TAU * (spec.waves + 1) * t + phases[1]) * 0.45f
        val c = sin(TAU * (spec.waves * 2 + 1) * t + phases[2]) * 0.18f
        return (a + b + c) / 1.4f
    }

    /** Alternating peaks and saddles of random height, roughened by smaller crags. */
    private fun jagged(t: Float): Float {
        val position = t * steps.size
        val index = floor(position).toInt() % steps.size
        val fraction = position - floor(position)
        val slope = peak(index) + (peak((index + 1) % steps.size) - peak(index)) * fraction
        val fine = t * rubble.size
        val crag = floor(fine).toInt() % rubble.size
        val here = rubble[crag]
        val next = rubble[(crag + 1) % rubble.size]
        return slope + (here + (next - here) * (fine - floor(fine))) * 0.16f
    }

    private fun peak(index: Int): Float {
        val level = steps[index]
        return if (index % 2 == 0) 0.35f + 0.65f * level else -0.9f + 0.7f * level
    }

    /** Flat-topped plateaus with steep shoulders. */
    private fun mesa(t: Float): Float {
        val position = t * steps.size
        val index = floor(position).toInt() % steps.size
        val fraction = position - floor(position)
        val here = plateau(index)
        val next = plateau((index + 1) % steps.size)
        return here + (next - here) * smoothstep(0.78f, 1f, fraction)
    }

    private fun plateau(index: Int) = if (index % 2 == 0) 0.25f + 0.75f * steps[index] else -1f + 0.4f * steps[index]

    /** Rounded wave crests meeting in sharp troughs. */
    private fun scallop(t: Float): Float {
        val local = t * spec.waves - floor(t * spec.waves)
        val arc = sqrt(1f - (abs(local * 2f - 1f)).let { it * it })
        return arc * 2f - 1f
    }

    companion object {
        /** Crags between two major corners of a [RidgeShape.JAGGED] crest. */
        const val JAGGED_DETAIL = 6
    }
}
