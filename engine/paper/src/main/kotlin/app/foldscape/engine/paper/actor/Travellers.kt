package app.foldscape.engine.paper.actor

import app.foldscape.engine.core.TAU
import app.foldscape.engine.core.smoothstep
import app.foldscape.engine.core.wrap
import app.foldscape.engine.paper.render.QuadBuffer
import app.foldscape.engine.paper.scene.Rig
import app.foldscape.engine.theme.ActorSpec
import app.foldscape.engine.theme.ControlTable
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private const val EDGE = 0.16f

/** Cars, vans and bikes on a two-lane road. The far lane runs the other way. */
class Traffic(
    spec: ActorSpec,
    rigs: List<Rig>,
    controls: ControlTable,
) : Actor(spec, rigs, controls) {
    private val lanes = Array(2) { Track(MAX_AMOUNT / 2, random) }
    private val rolled = FloatArray(2)

    override fun onDraw(
        out: QuadBuffer,
        frame: ActorFrame,
    ) {
        // Far lane first, so near cars pass in front of it.
        drawLane(1, amount / 2, spec.y + spec.spread, -spec.pace * 0.82f, 0.92f, out, frame)
        drawLane(0, amount - amount / 2, spec.y, spec.pace, 1f, out, frame)
    }

    private fun drawLane(
        lane: Int,
        count: Int,
        y: Float,
        pace: Float,
        scale: Float,
        out: QuadBuffer,
        frame: ActorFrame,
    ) {
        if (count == 0) return
        val span = max(frame.viewWidth + 2 * EDGE, max(count * 0.34f, 1.25f))
        val track = lanes[lane]
        track.arrange(count, span)
        val step = pace * speed * frame.dt
        rolled[lane] = wrap(rolled[lane] + step / WHEEL_RADIUS, TAU)
        for (i in 0 until count) {
            val x = track.advance(i, step - frame.layerShift) - EDGE
            if (x > frame.viewWidth + EDGE) continue
            pose.spin = abs(rolled[lane])
            val bump = 0.0004f * sin(rolled[lane] * 2f + i)
            val index = i * 2 + lane
            place.place(x, y + bump, size * scale, flip = pace < 0f)
            rigs[index % rigs.size].draw(out, place, finish, pose, inkFor(index))
        }
    }

    private companion object {
        const val WHEEL_RADIUS = 0.0064f
    }
}

/** People and animals on foot. The gait follows the distance covered, so feet never slide. */
class Walkers(
    spec: ActorSpec,
    rigs: List<Rig>,
    controls: ControlTable,
) : Actor(spec, rigs, controls) {
    private val track = Track(MAX_AMOUNT, random)
    private val pace = FloatArray(MAX_AMOUNT) { random.range(0.85f, 1.2f) }
    private val lane = FloatArray(MAX_AMOUNT) { random.nextFloat() }.apply { sortDescending() }
    private val leftward = BooleanArray(MAX_AMOUNT) { random.nextFloat() < 0.4f && !spec.oneWay }
    private val gait = FloatArray(MAX_AMOUNT) { random.nextFloat() * TAU }

    /** Runners cover more ground per step. */
    private val stride = if (abs(spec.pace) > 0.04f) 0.058f else 0.034f

    override fun onDraw(
        out: QuadBuffer,
        frame: ActorFrame,
    ) {
        val count = amount.coerceAtMost(MAX_AMOUNT)
        track.arrange(count, max(frame.viewWidth + 2 * MARGIN, 0.72f))
        for (i in 0 until count) {
            val step = spec.pace * pace[i] * speed * frame.dt
            gait[i] = wrap(gait[i] + step / (stride * size) * TAU, TAU)
            val x = track.advance(i, (if (leftward[i]) -step else step) - frame.layerShift) - MARGIN
            if (x > frame.viewWidth + MARGIN) continue
            pose.gait = gait[i]
            // Each stride lifts the body twice: once over either leg.
            val bob = 0.0011f * size * abs(cos(gait[i]))
            place.place(x, spec.y + spec.spread * lane[i] + bob, size, leftward[i])
            rigs[i % rigs.size].draw(out, place, finish, pose, inkFor(i))
        }
    }

    private companion object {
        const val MARGIN = 0.05f
    }
}

/** Birds in a loose wedge. They beat their wings, then glide. */
class Flock(
    spec: ActorSpec,
    rigs: List<Rig>,
    controls: ControlTable,
) : Actor(spec, rigs, controls) {
    private val track = Track(1, random)
    private val offsets = FloatArray(MAX_AMOUNT) { random.range(-0.012f, 0.012f) }
    private val beat = FloatArray(MAX_AMOUNT) { random.nextFloat() * TAU }
    private var clock = 0f

    override fun onDraw(
        out: QuadBuffer,
        frame: ActorFrame,
    ) {
        val count = amount.coerceAtMost(MAX_AMOUNT)
        val margin = 0.06f + count * 0.022f
        track.arrange(1, max(frame.viewWidth + 2 * margin, 0.95f))
        val step = spec.pace * speed * frame.dt
        val lead = track.advance(0, step - frame.layerShift) - margin
        clock = wrap(clock + frame.dt * 0.35f * speed, TAU)
        for (i in 0 until count) {
            val row = (i + 1) / 2
            val side = if (i % 2 == 0) 1f else -1f
            beat[i] = wrap(beat[i] + frame.dt * speed * (8.4f + (i % 3)), TAU * GLIDE_CYCLE)
            // One long glide per cycle holds the wings just above level.
            pose.gait = if (beat[i] > TAU * FLAPS) 0.55f else beat[i]
            val y = spec.y + spec.spread * sin(clock + i * 0.22f) + side * row * 0.011f + offsets[i]
            place.place(lead - row * 0.030f + offsets[i], y, size, flip = spec.pace < 0f)
            rigs[i % rigs.size].draw(out, place, finish, pose, inkFor(i))
        }
    }

    private companion object {
        const val FLAPS = 5f
        const val GLIDE_CYCLE = 8f
    }
}

/** Boats and balloons: slow travel with a gentle rise, fall and tilt. */
class Drifters(
    spec: ActorSpec,
    rigs: List<Rig>,
    controls: ControlTable,
    /** Tilt in radians. Boats roll more than balloons sway. */
    private val roll: Float,
    /** Balloons and gliders stay on the ground in rain and snow. */
    private val fairWeather: Boolean = false,
) : Actor(spec, rigs, controls) {
    private val track = Track(MAX_AMOUNT, random)
    private val pace = FloatArray(MAX_AMOUNT) { random.range(0.75f, 1.25f) }
    private val level = FloatArray(MAX_AMOUNT) { random.nextFloat() }.apply { sortDescending() }
    private val phase = FloatArray(MAX_AMOUNT) { random.nextFloat() * TAU }
    private var clock = 0f

    override fun onDraw(
        out: QuadBuffer,
        frame: ActorFrame,
    ) {
        if (fairWeather) finish.opacity = 1f - smoothstep(0.05f, 0.3f, frame.air.rain + frame.air.snow)
        if (finish.opacity <= 0f) return
        val count = amount.coerceAtMost(MAX_AMOUNT)
        track.arrange(count, max(frame.viewWidth + 2 * EDGE, max(0.8f, count * 0.24f)))
        clock = wrap(clock + frame.dt * (0.8f + frame.air.wind * 0.6f), TAU)
        for (i in 0 until count) {
            val step = spec.pace * pace[i] * speed * frame.dt
            val x = track.advance(i, step - frame.layerShift) - EDGE
            if (x > frame.viewWidth + EDGE) continue
            // Distance shrinks things: the farther row is drawn smaller.
            val scale = size * (1.12f - 0.3f * level[i])
            val y = spec.y + spec.spread * level[i] + 0.0022f * sin(clock + phase[i])
            place.place(x, y, scale, flip = spec.pace < 0f, angle = roll * sin(clock + phase[i] + 1.1f))
            rigs[i % rigs.size].draw(out, place, finish, pose, inkFor(i))
        }
    }
}
