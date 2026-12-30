package app.foldscape.engine.paper.actor

import app.foldscape.engine.core.Atmosphere
import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.render.Affine
import app.foldscape.engine.paper.render.Finish
import app.foldscape.engine.paper.render.QuadBuffer
import app.foldscape.engine.paper.scene.Pose
import app.foldscape.engine.paper.scene.Rig
import app.foldscape.engine.theme.ActorSpec
import app.foldscape.engine.theme.ControlId
import app.foldscape.engine.theme.ControlTable

/** What an actor may know about the current frame. One instance is reused for all of them. */
class ActorFrame(
    val air: Atmosphere,
) {
    /** Seconds since the last frame, already scaled by the global animation speed. */
    var dt = 0f

    /** Visible width in world units. */
    var viewWidth = 0.45f

    /** Scroll position of the actor's layer, within one period. */
    var layerOffset = 0f

    /** How far the layer scrolled since the last frame. */
    var layerShift = 0f
    var layerPeriod = 1f
    var layerHaze = 0f
}

/**
 * Something that moves by itself.
 *
 * Subclasses implement one [app.foldscape.engine.theme.Behavior] and stay generic: which art,
 * how many and how fast all come from the manifest, and from the user through [ControlTable].
 * [draw] runs every frame and must not allocate.
 */
abstract class Actor(
    protected val spec: ActorSpec,
    protected val rigs: List<Rig>,
    protected val controls: ControlTable,
) {
    protected val random = SeededRandom(spec.seed * 7919 + spec.id.length)
    protected val inks: List<Ink> = spec.inks.map(Ink::named)
    protected val place = Affine()
    protected val finish = Finish()
    protected val pose = Pose()

    private val visibleSlot = controls.slot(spec.id, ControlId.VISIBLE)
    private val speedSlot = controls.slot(spec.id, ControlId.SPEED)
    private val amountSlot = controls.slot(spec.id, ControlId.AMOUNT)
    private val sizeSlot = controls.slot(spec.id, ControlId.SIZE)

    protected val speed: Float get() = controls.read(speedSlot, 1f)
    protected val amount: Int get() = (controls.read(amountSlot, 1f) + 0.5f).toInt()
    protected val size: Float get() = controls.read(sizeSlot, 1f) * spec.scale

    fun draw(
        out: QuadBuffer,
        frame: ActorFrame,
    ) {
        if (controls.read(visibleSlot, 1f) < 0.5f || amount == 0) return
        finish.haze = frame.layerHaze
        finish.opacity = 1f
        finish.shadow = 1f
        pose.lampsLit = frame.air.night > 0.3f || frame.air.rain + frame.air.fog > 0.1f
        pose.raining = frame.air.rain > 0.12f
        onDraw(out, frame)
    }

    protected abstract fun onDraw(
        out: QuadBuffer,
        frame: ActorFrame,
    )

    protected fun inkFor(index: Int): Ink? = if (inks.isEmpty()) null else inks[index % inks.size]

    protected companion object {
        /** Largest population any control may ask for. Sizes per-individual arrays. */
        const val MAX_AMOUNT = 16
    }
}
