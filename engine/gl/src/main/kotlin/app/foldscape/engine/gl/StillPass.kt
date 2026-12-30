package app.foldscape.engine.gl

import android.graphics.Bitmap
import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * One picture that fills the surface.
 *
 * Ready within milliseconds, so it can stand in until a scene has been prepared.
 */
class StillPass(
    picture: Bitmap,
) {
    private val program = GlProgram(VERTEX, FRAGMENT, listOf("aPosition"))
    private val light = program.uniform("uLight")
    private val texture = GlTexture.of(picture)
    private val corners = GlBuffer.vertices()

    init {
        GLES20.glUniform1i(program.also { it.use() }.uniform("uPicture"), 0)
        val quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer()
        quad.put(floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f)).flip()
        corners.uploadStatic(32, quad)
    }

    /**
     * Draws over the whole viewport.
     *
     * @param opacity below 1 needs blending with premultiplied colours
     * @param brightness 1 shows the picture as it is
     */
    fun draw(
        opacity: Float,
        brightness: Float,
    ) {
        program.use()
        texture.bind(0)
        GLES20.glUniform2f(light, opacity * brightness, opacity)
        corners.bind()
        GLES20.glEnableVertexAttribArray(0)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    fun release() {
        program.release()
        texture.release()
        corners.release()
    }

    private companion object {
        // Rows of a bitmap run from top to bottom.
        const val VERTEX =
            """
            attribute vec2 aPosition;
            varying highp vec2 vPlace;

            void main() {
                gl_Position = vec4(aPosition * 2.0 - 1.0, 0.0, 1.0);
                vPlace = vec2(aPosition.x, 1.0 - aPosition.y);
            }
            """

        const val FRAGMENT =
            """
            precision mediump float;
            uniform sampler2D uPicture;
            uniform vec2 uLight;
            varying highp vec2 vPlace;

            void main() {
                gl_FragColor = vec4(texture2D(uPicture, vPlace).rgb * uLight.x, uLight.y);
            }
            """
    }
}
