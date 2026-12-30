package app.foldscape.engine.paper.actor

import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.core.TAU
import app.foldscape.engine.core.clamp01
import app.foldscape.engine.core.wrap
import app.foldscape.engine.paper.render.QuadBuffer
import app.foldscape.engine.paper.scene.Rig
import app.foldscape.engine.theme.ActorSpec
import app.foldscape.engine.theme.ControlTable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** An actor fixed to a point of its layer, repeated wherever the layer repeats. */
abstract class Fixture(
    spec: ActorSpec,
    rigs: List<Rig>,
    controls: ControlTable,
) : Actor(spec, rigs, controls) {
    protected inline fun forEachCopy(
        frame: ActorFrame,
        reach: Float,
        action: (Float) -> Unit,
    ) {
        var x = spec.x - frame.layerOffset - frame.layerPeriod
        while (x < frame.viewWidth + reach) {
            if (x > -reach) action(x)
            x += frame.layerPeriod
        }
    }
}

/** Windmill sails, driven by the wind. */
class Rotor(
    spec: ActorSpec,
    rigs: List<Rig>,
    controls: ControlTable,
) : Fixture(spec, rigs, controls) {
    private var angle = random.nextFloat() * TAU

    override fun onDraw(
        out: QuadBuffer,
        frame: ActorFrame,
    ) {
        angle = wrap(angle - frame.dt * speed * (0.35f + frame.air.wind * 1.4f), TAU)
        forEachCopy(frame, reach = 0.12f) { x ->
            place.place(x, spec.y, size, angle = angle)
            rigs[0].draw(out, place, finish, pose)
        }
    }
}

/** A lighthouse lamp. Two opposed beams sweep around and flare when they point at the viewer. */
class Beacon(
    spec: ActorSpec,
    rigs: List<Rig>,
    controls: ControlTable,
) : Fixture(spec, rigs, controls) {
    private val beam = rigs[0]
    private val flare = rigs[1]
    private var angle = 0f

    override fun onDraw(
        out: QuadBuffer,
        frame: ActorFrame,
    ) {
        if (!pose.lampsLit) return
        angle = wrap(angle + frame.dt * speed * 0.7f, TAU)
        // Rotation about a vertical axis, seen from the side: length follows the cosine.
        val across = cos(angle)
        val toward = abs(sin(angle))
        forEachCopy(frame, reach = 0.5f) { x ->
            finish.opacity = 0.75f * clamp01(abs(across) * 1.6f)
            place.place(x, spec.y, size * max(0.15f, abs(across)), flip = across < 0f)
            beam.draw(out, place, finish, pose)
            finish.opacity *= 0.55f
            place.place(x, spec.y, size * max(0.15f, abs(across)) * 0.8f, flip = across >= 0f)
            beam.draw(out, place, finish, pose)
            finish.opacity = 0.45f + 0.55f * toward * toward
            place.place(x, spec.y, size * (0.8f + 0.5f * toward))
            flare.draw(out, place, finish, pose)
        }
    }
}

/** Fish and whales. Each waits below the surface, then arcs through the air. */
class Leapers(
    spec: ActorSpec,
    rigs: List<Rig>,
    controls: ControlTable,
) : Actor(spec, rigs, controls) {
    private val places = SeededRandom(spec.seed * 31 + 5)
    private val clock = FloatArray(MAX_AMOUNT) { random.nextFloat() * REST }
    private val x = FloatArray(MAX_AMOUNT) { random.nextFloat() }
    private val leftward = BooleanArray(MAX_AMOUNT) { random.nextFloat() < 0.5f }

    override fun onDraw(
        out: QuadBuffer,
        frame: ActorFrame,
    ) {
        for (i in 0 until amount.coerceAtMost(MAX_AMOUNT)) {
            clock[i] += frame.dt * speed
            if (clock[i] > REST + JUMP) {
                clock[i] = 0f
                x[i] = places.nextFloat()
                leftward[i] = places.nextFloat() < 0.5f
            }
            val t = (clock[i] - REST) / JUMP
            if (t < 0f) continue
            val direction = if (leftward[i]) -1f else 1f
            val height = spec.spread * 4f * t * (1f - t)
            val travel = abs(spec.pace) * (t - 0.5f) * direction
            val tilt = atan2(spec.spread * 4f * (1f - 2f * t), abs(spec.pace)) * direction
            place.place(x[i] * frame.viewWidth + travel, spec.y + height, size, leftward[i], tilt)
            // The arc starts and ends under water, where the next wave layer hides it.
            rigs[i % rigs.size].draw(out, place, finish, pose, inkFor(i))
        }
    }

    private companion object {
        const val REST = 7f
        const val JUMP = 1.9f
    }
}

/** A locomotive (first art), carriages (second) and, for steam engines, smoke (third). */
class Train(
    spec: ActorSpec,
    rigs: List<Rig>,
    controls: ControlTable,
) : Actor(spec, rigs, controls) {
    private val engine = rigs[0]
    private val carriage = rigs[1]
    private val smoke = rigs.getOrNull(2)
    private var x = 0.12f
    private var rolled = 0f
    private var puff = 0f

    override fun onDraw(
        out: QuadBuffer,
        frame: ActorFrame,
    ) {
        val coaches = amount
        val length = (coaches + 1) * COACH * size
        val lap = frame.viewWidth + length + GAP
        val step = spec.pace * speed * frame.dt
        x += step - frame.layerShift
        if (x > frame.viewWidth + GAP) x -= lap
        if (x < -length - GAP) x += lap
        rolled = wrap(rolled + step / (0.0064f * size), TAU)
        puff = wrap(puff + step * 14f, PUFFS.toFloat())

        pose.spin = rolled
        for (i in coaches downTo 1) {
            place.place(x - i * COACH * size, spec.y, size)
            carriage.draw(out, place, finish, pose, inkFor(i))
        }
        place.place(x, spec.y, size)
        engine.draw(out, place, finish, pose)
        if (smoke == null) return
        finish.shadow = 0.35f
        for (i in 0 until PUFFS) {
            val age = wrap(puff + i, PUFFS.toFloat()) / PUFFS
            finish.opacity = 0.42f * sin(age * PI.toFloat())
            val rise = 0.048f + 0.05f * age
            place.place(x + (STACK - age * 0.17f) * size, spec.y + rise * size, size * (0.35f + 1.1f * age))
            smoke.draw(out, place, finish, pose)
        }
        finish.opacity = 1f
    }

    private companion object {
        const val COACH = 0.113f
        const val STACK = 0.036f
        const val GAP = 0.45f
        const val PUFFS = 12
    }
}
