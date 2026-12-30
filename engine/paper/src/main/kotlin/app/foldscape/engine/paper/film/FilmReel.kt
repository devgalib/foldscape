package app.foldscape.engine.paper.film

import android.opengl.GLES20
import app.foldscape.engine.gl.GlBuffer
import app.foldscape.engine.gl.GlProgram

/**
 * A [Film] on the GPU.
 *
 * All drawings are uploaded once. Showing one is a single draw call with two uniforms, so the
 * CPU has nothing to do between drawings. Edges are smoothed by a rim one pixel wide around every
 * shape, which costs less than multisampling and works on every device.
 */
internal class FilmReel(
    private val film: Film,
    private val mesh: FilmMesh = FilmMesh(film),
) {
    private val program = GlProgram(VERTEX, FRAGMENT, listOf("aPosition", "aNormal", "aPaint"))
    private val place = program.uniform("uPlace")
    private val pixel = program.uniform("uPixel")
    private val colors = program.uniform("uColors")
    private val light = program.uniform("uLight")
    private val table = FloatArray(MAX_COLORS * 3)
    private val vertices = GlBuffer.vertices()
    private val indices = GlBuffer.indices()

    init {
        require(film.colors.size <= MAX_COLORS) { "a film has at most $MAX_COLORS colours" }
        paint(film.colors)
        mesh.upload(vertices, indices)
    }

    /** Changes colours at once, without touching the drawings. */
    fun paint(chosen: IntArray) =
        chosen.forEachIndexed { i, color ->
            for (channel in 0 until 3) table[i * 3 + channel] = (color shr (16 - 8 * channel) and 0xFF) / 255f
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
        val start = mesh.firstVertex[drawing] * STRIDE
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_SHORT, false, STRIDE, start)
        GLES20.glVertexAttribPointer(1, 2, GLES20.GL_BYTE, false, STRIDE, start + 4)
        GLES20.glVertexAttribPointer(2, 2, GLES20.GL_UNSIGNED_BYTE, false, STRIDE, start + 6)
        GLES20.glDrawElements(
            GLES20.GL_TRIANGLES,
            mesh.firstIndex[drawing + 1] - mesh.firstIndex[drawing],
            GLES20.GL_UNSIGNED_SHORT,
            mesh.firstIndex[drawing] * 2,
        )
    }

    fun release() {
        program.release()
        vertices.release()
        indices.release()
    }

    companion object {
        /** Vertex attributes the film needs. */
        const val ATTRIBUTES = 3
        private const val STRIDE = FilmMesh.STRIDE
        private const val MAX_COLORS = 8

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
