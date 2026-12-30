package app.foldscape.engine.paper.render

import app.foldscape.engine.core.smoothstep
import app.foldscape.engine.paper.scene.Pose
import app.foldscape.engine.paper.scene.Rig
import app.foldscape.engine.paper.scene.SystemArt
import kotlin.math.roundToInt
import kotlin.math.sin

/** Lanterns, crescents and stars on cords from the upper edge of the screen. */
class Festoon internal constructor(
    rig: (String) -> Rig,
) {
    private val cord = rig(SystemArt.CORD)
    private val ornaments = SystemArt.ORNAMENTS.map(rig)
    private val line = Affine()
    private val place = Affine()
    private val finish = Finish()
    private val pose = Pose()

    /**
     * @param sway phase of the wind, in radians
     * @param unfold 0 while everything is still pulled up, 1 when it hangs
     */
    internal fun draw(
        out: QuadBuffer,
        aspect: Float,
        sway: Float,
        night: Float,
        unfold: Float,
    ) {
        finish.haze = 0f
        finish.shadow = 0.85f
        finish.opacity = 1f
        pose.lampsLit = night > 0.25f
        // Wide screens repeat the row instead of stretching it.
        val rows = (aspect / ROW).roundToInt().coerceAtLeast(1)
        val width = aspect / rows
        for (row in 0 until rows) {
            for (i in 0 until HANGING.size / FIELDS) {
                val at = i * FIELDS
                val length = HANGING[at + 1]
                val drop = smoothstep(0f, 1f, unfold * 1.6f - 0.6f * i / (HANGING.size / FIELDS))
                // Long cords swing slower and wider. Both rates are whole, so the phase can wrap.
                val beat = if (length > 0.12f) 1f else 2f
                val swing = sin(sway * beat + i * 2.3f + row * 1.1f)
                val x = width * (row + HANGING[at])
                line.place(x, TOP + (1f - drop) * (length + 0.16f), 1f, angle = swing * 0.020f)
                val lineLength = length + TOP - 1f
                place.attach(line, 0f, -lineLength, swing * 0.028f * sin(i * 1.3f + 1f), HANGING[at + 3], HANGING[at + 3])
                line.stretch(1f, lineLength * 1000f / SystemArt.CORD_LENGTH)
                cord.draw(out, line, finish, pose)
                ornaments[HANGING[at + 2].toInt()].draw(out, place, finish, pose)
            }
        }
    }

    private companion object {
        const val FIELDS = 4

        /** Width of one row of ornaments, about that of a phone. */
        const val ROW = 0.46f

        /** Cords start just above the screen, so that their ends never show. */
        const val TOP = 1.02f

        /** Position across the row, length of cord, which ornament, and its size. The middle stays free for a clock. */
        val HANGING =
            floatArrayOf(
                0.105f,
                0.128f,
                0f,
                1f,
                0.265f,
                0.056f,
                3f,
                0.8f,
                0.420f,
                0.094f,
                2f,
                0.62f,
                0.575f,
                0.050f,
                1f,
                0.84f,
                0.745f,
                0.044f,
                3f,
                0.66f,
                0.895f,
                0.168f,
                2f,
                1f,
            )
    }
}
