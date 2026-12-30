package app.foldscape.engine.paper.film

import android.opengl.GLES20
import app.foldscape.engine.gl.GlBuffer
import app.foldscape.engine.gl.GlProgram
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * A [Film] on the GPU.
 *
 * All drawings are uploaded once. Showing one is a single draw call with two uniforms, so the
 * CPU has nothing to do between drawings. Edges are smoothed by a rim one pixel wide around every
 * shape, which costs less than multisampling and works on every device.
 */
internal class FilmReel(
    private val film: Film,
) {
    private val program = GlProgram(VERTEX, FRAGMENT, listOf("aPosition", "aNormal", "aPaint"))
    private val place = program.uniform("uPlace")
    private val pixel = program.uniform("uPixel")
    private val colors = program.uniform("uColors")
    private val light = program.uniform("uLight")
    private val table = FloatArray(MAX_COLORS * 3)
    private val vertices = GlBuffer.vertices()
    private val indices = GlBuffer.indices()
    private val firstVertex = IntArray(film.drawings.size)
    private val firstIndex = IntArray(film.drawings.size + 1)

    init {
        require(film.colors.size <= MAX_COLORS) { "a film has at most $MAX_COLORS colours" }
        paint(film.colors)
        upload()
    }

    /** Changes colours at once, without touching the drawings. */
    fun paint(chosen: IntArray) =
        chosen.forEachIndexed { i, color ->
            for (channel in 0 until 3) table[i * 3 + channel] = (color shr (16 - 8 * channel) and 0xFF) / 255f
        }

    private fun upload() {
        val points = film.drawings.sumOf { drawing -> drawing.sumOf { it.outline.size / 2 } }
        val mesh = ByteBuffer.allocateDirect(points * 2 * STRIDE).order(ByteOrder.nativeOrder())
        // Each point gives one triangle at most, and each edge two for the rim.
        val order = ByteBuffer.allocateDirect(points * 9 * 2).order(ByteOrder.nativeOrder())
        film.drawings.forEachIndexed { index, drawing ->
            firstVertex[index] = mesh.position() / STRIDE
            firstIndex[index] = order.position() / 2
            var base = 0
            for (shape in drawing) base += add(shape, base, mesh, order)
            check(base <= 0xFFFF) { "drawing $index is too detailed" }
        }
        firstIndex[film.drawings.size] = order.position() / 2
        vertices.uploadStatic(mesh.position(), mesh.also { it.limit(it.position()).position(0) })
        val used = order.position()
        indices.uploadStatic(used, order.also { it.limit(used).position(0) })
    }

    private fun add(
        shape: FilmShape,
        base: Int,
        mesh: ByteBuffer,
        order: ByteBuffer,
    ): Int {
        if (Tessellator.isTiny(shape.outline)) return 0
        val outline = if (Tessellator.area(shape.outline) < 0f) Tessellator.reversed(shape.outline) else shape.outline
        val normals = Tessellator.normals(outline)
        val n = outline.size / 2
        for (i in 0 until n) {
            for (side in 0..1) {
                mesh.putShort((outline[i * 2] * SUBPIXELS).toInt().toShort())
                mesh.putShort((outline[i * 2 + 1] * SUBPIXELS).toInt().toShort())
                mesh.put((normals[i * 2] * NORMAL_SCALE).toInt().coerceIn(-127, 127).toByte())
                mesh.put((normals[i * 2 + 1] * NORMAL_SCALE).toInt().coerceIn(-127, 127).toByte())
                mesh.put(shape.color.toByte())
                mesh.put(side.toByte())
            }
        }
        for (corner in Tessellator.triangles(outline)) order.putShort((base + corner * 2).toShort())
        for (i in 0 until n) {
            val a = base + i * 2
            val b = base + (i + 1) % n * 2
            for (corner in intArrayOf(a, a + 1, b, b, a + 1, b + 1)) order.putShort(corner.toShort())
        }
        return n * 2
    }

    /**
     * Draws one picture with the figures standing on the lower edge of the screen. The caller switches [ATTRIBUTES] on.
     *
     * @param size 1 fits the figures to the width of a phone, or shows a wide screen as filmed
     * @param night 0 in daylight. Moonlight takes the glare off white cloth, and leaves the rest nearly alone
     */
    fun draw(
        drawing: Int,
        width: Int,
        height: Int,
        size: Float,
        night: Float,
    ) {
        val scale = minOf(FILL * width / (film.right - film.left), height / film.height.toFloat()) * size
        val centre = (film.left + film.right) / 2f
        program.use()
        GLES20.glUniform3fv(colors, MAX_COLORS, table, 0)
        GLES20.glUniform1f(pixel, 1f / scale)
        GLES20.glUniform3f(light, 1f - 0.17f * night, 1f - 0.16f * night, 1f - 0.12f * night)
        GLES20.glUniform4f(place, 2f * scale / width, -2f * scale / height, -2f * scale * centre / width, -1f + 2f * scale * film.height / height)
        vertices.bind()
        indices.bind()
        val start = firstVertex[drawing] * STRIDE
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_SHORT, false, STRIDE, start)
        GLES20.glVertexAttribPointer(1, 2, GLES20.GL_BYTE, false, STRIDE, start + 4)
        GLES20.glVertexAttribPointer(2, 2, GLES20.GL_UNSIGNED_BYTE, false, STRIDE, start + 6)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, firstIndex[drawing + 1] - firstIndex[drawing], GLES20.GL_UNSIGNED_SHORT, firstIndex[drawing] * 2)
    }

    fun release() {
        program.release()
        vertices.release()
        indices.release()
    }

    companion object {
        /** Vertex attributes the film needs. */
        const val ATTRIBUTES = 3
        private const val STRIDE = 8
        private const val MAX_COLORS = 8
        private const val SUBPIXELS = 16f
        private const val NORMAL_SCALE = 60f

        /** Share of the width that the figures may use. */
        private const val FILL = 0.94f

        private const val VERTEX =
            """
            attribute vec2 aPosition;
            attribute vec2 aNormal;
            attribute vec2 aPaint;
            uniform highp vec4 uPlace;
            uniform highp float uPixel;
            uniform vec3 uColors[8];
            uniform vec3 uLight;
            varying mediump vec4 vColor;

            void main() {
                float outside = aPaint.y;
                highp vec2 p = aPosition / 16.0 + aNormal / 60.0 * uPixel * (outside - 0.5);
                gl_Position = vec4(p * uPlace.xy + uPlace.zw, 0.0, 1.0);
                vColor = vec4(uColors[int(aPaint.x + 0.5)] * uLight, 1.0) * (1.0 - outside);
            }
            """

        private const val FRAGMENT =
            """
            precision mediump float;
            varying mediump vec4 vColor;

            void main() {
                gl_FragColor = vColor;
            }
            """
    }
}
