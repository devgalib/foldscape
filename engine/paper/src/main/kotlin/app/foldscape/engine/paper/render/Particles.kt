package app.foldscape.engine.paper.render

import android.opengl.GLES20
import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.gl.GlBuffer
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** One immutable field of quads, reused for rain, snow, leaves, petals, ripples and stars. */
internal class Particles {
    private val buffer = GlBuffer.vertices()

    init {
        val random = SeededRandom(99)
        val vertices = ByteBuffer.allocateDirect(CAPACITY * 4 * STRIDE).order(ByteOrder.nativeOrder()).asFloatBuffer()
        repeat(CAPACITY) { i ->
            // The golden ratio spreads any prefix of the field evenly, so density can grow smoothly.
            val x = (i * 0.61803398f) % 1f
            val y = random.nextFloat()
            // Whole multiples of 1/64 return to the same place when time wraps at 64 seconds.
            val speed = (40 + random.index(28)) / 64f
            val character = random.nextFloat()
            for (corner in CORNERS) {
                vertices
                    .put(x)
                    .put(y)
                    .put(speed)
                    .put(character)
                    .put(corner[0])
                    .put(corner[1])
            }
        }
        vertices.flip()
        buffer.uploadStatic(CAPACITY * 4 * STRIDE, vertices)
    }

    fun bind() {
        buffer.bind()
        GLES20.glVertexAttribPointer(0, 4, GLES20.GL_FLOAT, false, STRIDE, 0)
        GLES20.glVertexAttribPointer(1, 2, GLES20.GL_FLOAT, false, STRIDE, 16)
    }

    companion object {
        const val CAPACITY = 420
        const val TIME_WRAP = 64f
        private const val STRIDE = 24
        private val CORNERS =
            arrayOf(floatArrayOf(-1f, 1f), floatArrayOf(1f, 1f), floatArrayOf(1f, -1f), floatArrayOf(-1f, -1f))
    }
}
