package app.foldscape.engine.paper.scene

import app.foldscape.engine.core.TAU
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.art.ArtLibrary
import app.foldscape.engine.paper.art.Motion
import app.foldscape.engine.paper.art.PaperAtlas
import app.foldscape.engine.paper.art.Part
import app.foldscape.engine.paper.art.Sprite
import app.foldscape.engine.paper.render.Affine
import app.foldscape.engine.paper.render.Finish
import app.foldscape.engine.paper.render.QuadBuffer
import kotlin.math.sin

/** Joint inputs for one drawing of a [Rig]. */
class Pose {
    /** Turn of [Motion.SPIN] parts, in radians. */
    var spin = 0f

    /** Position in the walk or wing cycle, in radians. */
    var gait = 0f

    /** Lamps are skipped by day, when they would add nothing. */
    var lampsLit = true

    /** Umbrellas are up. */
    var raining = false
}

/**
 * A cutout with its parts resolved to atlas sprites.
 *
 * Looking art up by name happens once, here. Drawing walks plain arrays.
 */
class Rig private constructor(
    private val sprite: Sprite,
    private val behind: Array<Joint>,
    private val front: Array<Joint>,
) {
    private class Joint(
        val rig: Rig,
        val part: Part,
        val pivotX: Float,
        val pivotY: Float,
        val child: Joint?,
    ) {
        val transform = Affine()
    }

    /**
     * Draws the whole assembly.
     *
     * @param ink replaces the root's main ink, for recoloured individuals.
     */
    fun draw(
        out: QuadBuffer,
        at: Affine,
        finish: Finish,
        pose: Pose,
        ink: Ink? = null,
        detail: Ink? = null,
    ) {
        if (sprite.cutout.isLight && !pose.lampsLit) return
        for (joint in behind) draw(joint, out, at, finish, pose, ink)
        finish.ink = ink ?: sprite.cutout.ink
        finish.detail = detail ?: sprite.cutout.detail
        if (sprite.right > sprite.left) out.sprite(sprite, at, finish)
        for (joint in front) draw(joint, out, at, finish, pose, ink)
    }

    private fun draw(
        joint: Joint,
        out: QuadBuffer,
        parent: Affine,
        finish: Finish,
        pose: Pose,
        inherited: Ink?,
    ) {
        val part = joint.part
        if (part.inRain && !pose.raining) return
        val cycle = pose.gait + part.phase * TAU
        val angle =
            part.angle +
                when (part.motion) {
                    Motion.FIXED, Motion.FLAP -> 0f
                    Motion.SPIN -> -pose.spin
                    Motion.SWING -> part.swing * sin(cycle)
                    Motion.BEND -> part.swing * (0.5f + 0.5f * sin(cycle))
                }
        val fold = if (part.motion == Motion.FLAP) 0.2f + 0.8f * sin(cycle) else 1f
        joint.transform.attach(parent, joint.pivotX, joint.pivotY, angle, part.scale, part.scale * fold)
        val child = joint.child
        if (child != null) draw(child, out, joint.transform, finish, pose, inherited)
        // A part follows its owner's recolouring when it was authored in the owner's ink.
        val ink = part.ink ?: if (joint.rig.sprite.cutout.ink == sprite.cutout.ink) inherited else null
        joint.rig.draw(out, joint.transform, finish, pose, ink)
    }

    companion object {
        fun build(
            id: String,
            art: ArtLibrary,
            atlas: PaperAtlas,
        ): Rig {
            val cutout = art[id]
            val joints = cutout.parts.map { joint(it, art, atlas) }
            return Rig(
                sprite = atlas[id],
                behind = joints.filter { it.part.behind }.toTypedArray(),
                front = joints.filterNot { it.part.behind }.toTypedArray(),
            )
        }

        private fun joint(
            part: Part,
            art: ArtLibrary,
            atlas: PaperAtlas,
        ): Joint =
            Joint(
                rig = build(part.art, art, atlas),
                part = part,
                pivotX = part.x / PaperAtlas.UNITS,
                pivotY = -part.y / PaperAtlas.UNITS,
                child = part.child?.let { joint(it, art, atlas) },
            )
    }
}
