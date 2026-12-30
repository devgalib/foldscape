package app.foldscape.engine.paper.render

import kotlin.math.cos
import kotlin.math.sin

/** A reusable 2D transform. Chains rig joints without allocating. */
class Affine {
    var a = 1f
        private set
    var b = 0f
        private set
    var c = 0f
        private set
    var d = 1f
        private set
    var x = 0f
        private set
    var y = 0f
        private set

    /** Places a root piece: scale, then rotate, then move. */
    fun place(
        x: Float,
        y: Float,
        scale: Float,
        flip: Boolean = false,
        angle: Float = 0f,
    ): Affine {
        // Most pieces stand upright.
        val cos = if (angle == 0f) 1f else cos(angle)
        val sin = if (angle == 0f) 0f else sin(angle)
        val sx = if (flip) -scale else scale
        a = cos * sx
        b = sin * sx
        c = -sin * scale
        d = cos * scale
        this.x = x
        this.y = y
        return this
    }

    /** Scales along the piece's own axes, for streaks of water and for figures that turn. */
    fun stretch(
        alongX: Float,
        alongY: Float,
    ): Affine {
        a *= alongX
        b *= alongX
        c *= alongY
        d *= alongY
        return this
    }

    /** Places a piece jointed to [parent] at a local pivot. */
    fun attach(
        parent: Affine,
        pivotX: Float,
        pivotY: Float,
        angle: Float,
        scaleX: Float,
        scaleY: Float,
    ): Affine {
        val cos = if (angle == 0f) 1f else cos(angle)
        val sin = if (angle == 0f) 0f else sin(angle)
        val la = cos * scaleX
        val lb = sin * scaleX
        val lc = -sin * scaleY
        val ld = cos * scaleY
        val px = parent.a * pivotX + parent.c * pivotY + parent.x
        val py = parent.b * pivotX + parent.d * pivotY + parent.y
        val na = parent.a * la + parent.c * lb
        val nb = parent.b * la + parent.d * lb
        val nc = parent.a * lc + parent.c * ld
        val nd = parent.b * lc + parent.d * ld
        a = na
        b = nb
        c = nc
        d = nd
        x = px
        y = py
        return this
    }
}
