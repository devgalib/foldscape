package app.foldscape.engine.paper.render

import android.opengl.GLES20
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.art.Sprite
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.IntBuffer
import kotlin.math.max
import kotlin.math.min

/** Draws quads through the shared index buffer, which has to be bound. */
internal fun drawQuads(
    first: Int,
    count: Int,
) = GLES20.glDrawElements(GLES20.GL_TRIANGLES, count * 6, GLES20.GL_UNSIGNED_SHORT, first * 12)

/** Surface properties shared by the four corners of a quad. */
class Finish {
    var ink = Ink.WALL
    var detail = Ink.DARK
    var haze = 0f
    var shadow = 1f
    var opacity = 1f

    /** Wind response of the upper edge. The lower edge stays put. */
    var sway = 0f

    /** Vertical response to the swell. */
    var swell = 0f
}

/**
 * Packs quads into the interleaved layout read by the paper shader.
 *
 * | offset | attribute                                     |
 * |--------|-----------------------------------------------|
 * | 0      | position, 2 floats                            |
 * | 8      | atlas uv, 2 floats                            |
 * | 16     | grain uv, 2 floats                            |
 * | 24     | ink, detail, additive, swell as 4 bytes       |
 * | 28     | sway, haze, shadow, opacity as 4 bytes        |
 *
 * Static scenery and per-frame actors use the same layout, and so the same shader.
 */
class QuadBuffer(
    initialQuads: Int,
    /** Grain repeats per unit of atlas uv, so the texture is glued to moving pieces. */
    private val grainPerU: Float,
    private val grainPerV: Float,
) {
    private var data = IntArray(initialQuads * INTS_PER_QUAD)
    private var native: IntBuffer = allocate(data.size)
    var quads = 0
        private set

    /** Horizontal extent of everything written since [resetExtent]. */
    var minX = Float.MAX_VALUE
        private set
    var maxX = -Float.MAX_VALUE
        private set

    fun clear() {
        quads = 0
    }

    fun resetExtent() {
        minX = Float.MAX_VALUE
        maxX = -Float.MAX_VALUE
    }

    /** Draws [sprite] through [at]. */
    fun sprite(
        sprite: Sprite,
        at: Affine,
        finish: Finish,
    ) {
        val start = reserve()
        val material = material(finish, sprite.cutout.isLight)
        val still = effects(finish, 0f)
        val swaying = if (finish.sway == 0f) still else effects(finish, finish.sway)
        corner(start, at, sprite.left, sprite.top, sprite.u0, sprite.v0, material, swaying)
        corner(start + 8, at, sprite.right, sprite.top, sprite.u1, sprite.v0, material, swaying)
        corner(start + 16, at, sprite.right, sprite.bottom, sprite.u1, sprite.v1, material, still)
        corner(start + 24, at, sprite.left, sprite.bottom, sprite.u0, sprite.v1, material, still)
    }

    /** One vertical slice of a ridge: two upper corners, then two lower ones. */
    fun slice(
        x0: Float,
        x1: Float,
        topY0: Float,
        topY1: Float,
        bottomY0: Float,
        bottomY1: Float,
        u: Float,
        topV: Float,
        bottomV: Float,
        grainScale: Float,
        finish: Finish,
    ) {
        val start = reserve()
        val material = material(finish, additive = false)
        val effects = effects(finish, 0f)
        vertex(start, x0, topY0, u, topV, x0 * grainScale, -topY0 * grainScale, material, effects)
        vertex(start + 8, x1, topY1, u, topV, x1 * grainScale, -topY1 * grainScale, material, effects)
        vertex(start + 16, x1, bottomY1, u, bottomV, x1 * grainScale, -bottomY1 * grainScale, material, effects)
        vertex(start + 24, x0, bottomY0, u, bottomV, x0 * grainScale, -bottomY0 * grainScale, material, effects)
    }

    /** Contents as a direct buffer, positioned for upload. */
    fun toNative(): IntBuffer {
        if (native.capacity() < data.size) native = allocate(data.size)
        native.clear()
        native.put(data, 0, quads * INTS_PER_QUAD)
        native.flip()
        return native
    }

    /** Lets go of the memory. For geometry that the GPU has a copy of and that never changes. */
    fun drop() {
        quads = 0
        data = IntArray(0)
        native = allocate(0)
    }

    val sizeInBytes: Int get() = quads * INTS_PER_QUAD * 4

    private fun reserve(): Int {
        val start = quads * INTS_PER_QUAD
        if (start + INTS_PER_QUAD > data.size) data = data.copyOf(data.size * 2)
        quads++
        return start
    }

    private fun corner(
        offset: Int,
        at: Affine,
        lx: Float,
        ly: Float,
        u: Float,
        v: Float,
        material: Int,
        effects: Int,
    ) = vertex(
        offset,
        at.a * lx + at.c * ly + at.x,
        at.b * lx + at.d * ly + at.y,
        u,
        v,
        u * grainPerU,
        v * grainPerV,
        material,
        effects,
    )

    private fun vertex(
        offset: Int,
        x: Float,
        y: Float,
        u: Float,
        v: Float,
        grainU: Float,
        grainV: Float,
        material: Int,
        effects: Int,
    ) {
        minX = min(minX, x)
        maxX = max(maxX, x)
        data[offset] = x.toRawBits()
        data[offset + 1] = y.toRawBits()
        data[offset + 2] = u.toRawBits()
        data[offset + 3] = v.toRawBits()
        data[offset + 4] = grainU.toRawBits()
        data[offset + 5] = grainV.toRawBits()
        data[offset + 6] = material
        data[offset + 7] = effects
    }

    private fun material(
        finish: Finish,
        additive: Boolean,
    ) = pack(finish.ink.ordinal, finish.detail.ordinal, if (additive) 1 else 0, byte(finish.swell))

    private fun effects(
        finish: Finish,
        sway: Float,
    ) = pack(byte(sway), byte(finish.haze), byte(finish.shadow), byte(finish.opacity))

    private fun byte(value: Float) = (value * 255f + 0.5f).toInt().coerceIn(0, 255)

    /** Every supported Android ABI is little-endian, so the first byte is the lowest. */
    private fun pack(
        x: Int,
        y: Int,
        z: Int,
        w: Int,
    ) = x or (y shl 8) or (z shl 16) or (w shl 24)

    companion object {
        const val BYTES_PER_VERTEX = 32
        private const val INTS_PER_QUAD = 32

        private fun allocate(ints: Int): IntBuffer = ByteBuffer.allocateDirect(ints * 4).order(ByteOrder.nativeOrder()).asIntBuffer()
    }
}
