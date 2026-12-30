package app.foldscape.engine.paper.actor

import app.foldscape.engine.core.clamp01
import app.foldscape.engine.core.lerp
import app.foldscape.engine.core.smoothstep
import app.foldscape.engine.core.wrap
import app.foldscape.engine.paper.render.QuadBuffer
import app.foldscape.engine.paper.scene.Rig
import app.foldscape.engine.theme.ActorSpec
import app.foldscape.engine.theme.ControlTable
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * A waterfall: a thin veil (first art), pulses of water falling through it (second) and spray (third).
 *
 * Pulses accelerate and spread on the way down, as real ones do. That uneven fall, not the shape
 * of the veil, is what the eye reads as water.
 *
 * Rain feeds it. A stream with no flow of its own appears during a downpour and dries up later.
 */
class Cascade(
    spec: ActorSpec,
    rigs: List<Rig>,
    controls: ControlTable,
) : Fixture(spec, rigs, controls) {
    private val veil = rigs[0]
    private val pulse = rigs[1]
    private val spray = rigs[2]
    private val column = FloatArray(PULSES) { random.range(-1f, 1f) }
    private val start = FloatArray(PULSES) { random.nextFloat() }

    // Whole multiples of 1/16 return to the same place when the clock wraps.
    private val rate = FloatArray(PULSES) { (13 + random.index(8)) / 16f }
    private var clock = 0f

    override fun onDraw(
        out: QuadBuffer,
        frame: ActorFrame,
    ) {
        val air = frame.air
        val flow = clamp01(spec.flow + (1f - 0.6f * spec.flow) * air.runoff)
        if (flow < 0.04f) return
        val drop = spec.spread
        // Tall falls take longer: time grows with the root of the height.
        clock = wrap(clock + frame.dt * speed * 0.36f / max(0.2f, drop / 0.1f).pow(0.5f), 16f)
        val width = size * WIDTH * lerp(0.45f, 1.15f, flow)
        val lean = (air.wind - 0.25f) * 0.05f * drop / 0.2f
        val strength = smoothstep(0f, 0.5f, flow)
        finish.shadow = 0f
        forEachCopy(frame, reach = 0.1f) { x ->
            finish.opacity = 0.78f * strength
            place.place(x, spec.y, 1f).stretch(width / VEIL_HALF_WIDTH, drop / VEIL_HEIGHT)
            veil.draw(out, place, finish, pose)
            for (i in 0 until PULSES) {
                val t = wrap(start[i] + clock * rate[i], 1f)
                val fallen = t.pow(1.7f)
                finish.opacity = strength * 0.95f * smoothstep(0f, 0.12f, t) * (1f - smoothstep(0.72f, 1f, t))
                val spread = width * (0.55f + 0.75f * fallen)
                val length = drop * (0.05f + 0.13f * t)
                place
                    .place(x + column[i] * spread + lean * fallen * fallen, spec.y - drop * fallen, 1f)
                    .stretch(width * (0.20f + 0.26f * fallen) / PULSE_HALF_WIDTH, length / PULSE_HALF_HEIGHT)
                pulse.draw(out, place, finish, pose)
            }
            for (i in 0 until PUFFS) {
                val t = wrap(start[i] + clock * rate[i] * 0.5f, 1f)
                finish.opacity = 0.42f * strength * sin(t * PI.toFloat())
                val side = column[i] * width * (1.6f + 2.4f * t)
                place.place(x + side + lean, spec.y - drop + width * (0.3f + 1.5f * t), width * (1.6f + 2.2f * t) / PUFF_RADIUS)
                spray.draw(out, place, finish, pose)
            }
        }
    }

    private companion object {
        const val PULSES = 26
        const val PUFFS = 7

        /** Half the width of a full stream at size 1, in world units. */
        const val WIDTH = 0.012f

        // Extents of the art, in world units.
        const val VEIL_HALF_WIDTH = 0.02f
        const val VEIL_HEIGHT = 0.3f
        const val PULSE_HALF_WIDTH = 0.005f
        const val PULSE_HALF_HEIGHT = 0.024f
        const val PUFF_RADIUS = 0.026f
    }
}
