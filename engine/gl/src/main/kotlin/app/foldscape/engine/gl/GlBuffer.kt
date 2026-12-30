package app.foldscape.engine.gl

import android.opengl.GLES20
import java.nio.Buffer

/** A vertex or index buffer object. */
class GlBuffer private constructor(
    private val target: Int,
) {
    private val handle: Int = IntArray(1).also { GLES20.glGenBuffers(1, it, 0) }[0]

    fun bind() = GLES20.glBindBuffer(target, handle)

    /** Uploads geometry that will be drawn many times and never changed. */
    fun uploadStatic(
        bytes: Int,
        data: Buffer,
    ) {
        bind()
        GLES20.glBufferData(target, bytes, data, GLES20.GL_STATIC_DRAW)
    }

    /** Uploads this frame's geometry into fresh storage, so the driver never waits for the GPU. */
    fun uploadStream(
        bytes: Int,
        data: Buffer,
    ) {
        bind()
        GLES20.glBufferData(target, bytes, data, GLES20.GL_STREAM_DRAW)
    }

    fun release() = GLES20.glDeleteBuffers(1, intArrayOf(handle), 0)

    companion object {
        fun vertices() = GlBuffer(GLES20.GL_ARRAY_BUFFER)

        fun indices() = GlBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER)
    }
}
