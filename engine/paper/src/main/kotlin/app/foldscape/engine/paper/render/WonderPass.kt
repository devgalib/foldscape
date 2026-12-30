package app.foldscape.engine.paper.render

import android.opengl.GLES20
import app.foldscape.engine.gl.GlProgram

/**
 * Rainbow and northern lights: the only things here that are light and not paper.
 *
 * They are computed for each pixel of the sky, which is dear. But they are rare, and until the
 * first one appears not even their programs exist.
 */
internal class WonderPass(
    fragment: String,
) {
    private val program = GlProgram(Shaders.SKY_VERTEX, fragment, Shaders.SKY_ATTRIBUTES)
    private val aspect = program.uniform("uAspect")
    private val shape = program.uniform("uShape")

    /**
     * Draws over the sky. The caller binds the unit square.
     *
     * @param x meaning depends on the program: centre of the bow, or phase of the curtains
     */
    fun draw(
        width: Float,
        floor: Float,
        x: Float,
        y: Float,
        strength: Float,
    ) {
        program.use()
        GLES20.glUniform2f(aspect, width, floor)
        GLES20.glUniform4f(shape, x, y, strength, width)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    fun release() = program.release()

    companion object {
        /** A soft bow with a brighter sky inside it, as rain leaves it. Red is on the outside. */
        const val RAINBOW =
            """
            #ifdef GL_FRAGMENT_PRECISION_HIGH
            precision highp float;
            #else
            precision mediump float;
            #endif
            uniform vec4 uShape;
            varying highp vec2 vPosition;

            void main() {
                vec2 away = vPosition - uShape.xy;
                float d = length(away);
                float t = (d - 0.352) / 0.052;
                vec3 bow = exp(-pow((vec3(t) - vec3(0.80, 0.52, 0.24)) / vec3(0.20, 0.19, 0.20), vec3(2.0)));
                bow.r += 0.35 * exp(-pow((t - 0.05) / 0.12, 2.0));
                // Seen through moist air, no colour of it is pure.
                bow = mix(vec3(dot(bow, vec3(0.34))), bow, 0.62) * vec3(1.0, 0.93, 0.96);
                float edge = smoothstep(-0.25, 0.1, t) * (1.0 - smoothstep(0.95, 1.2, t));
                float inside = (1.0 - smoothstep(0.0, 1.0, t)) * smoothstep(0.1, 0.35, d);
                // It dissolves where the shower has already moved on.
                float veil = 0.62 + 0.38 * sin(vPosition.x * 9.0 + vPosition.y * 4.0 + 1.0);
                veil *= smoothstep(0.36, 0.56, vPosition.y);
                float a = uShape.z * veil;
                gl_FragColor = vec4(bow * edge * a * 0.23 + vec3(0.94, 0.97, 1.0) * inside * a * 0.05, a * (edge * 0.10 + inside * 0.05));
            }
            """

        /** Two curtains that fold slowly. The lower edge is sharp and green, the rays above fade into violet. */
        const val AURORA =
            """
            #ifdef GL_FRAGMENT_PRECISION_HIGH
            precision highp float;
            #else
            precision mediump float;
            #endif
            uniform vec4 uShape;
            varying highp vec2 vPosition;

            vec3 curtain(float x, float y, float base, float phase, float shift) {
                float fold = 0.040 * sin(x * 6.1 + phase + shift) + 0.017 * sin(x * 13.7 - 2.0 * phase + shift * 2.0);
                float h = y - base - fold;
                float along = x + 0.05 * sin(x * 8.0 + phase + shift);
                float ray = 0.60 + 0.24 * sin(along * 47.0 + 2.0 * phase + shift) + 0.16 * sin(along * 103.0 - phase);
                float patches = 0.52 + 0.48 * sin(x * 4.3 - phase + shift * 1.7);
                float glow = smoothstep(-0.016, 0.014, h) * exp(-max(h, 0.0) * (13.0 - 6.5 * ray)) * ray * patches;
                vec3 tint = mix(vec3(0.34, 0.86, 0.60), vec3(0.46, 0.40, 0.80), smoothstep(0.02, 0.19, h));
                return tint * glow;
            }

            void main() {
                float x = vPosition.x;
                float y = vPosition.y;
                vec3 light = curtain(x, y, 0.655, uShape.x, 0.7) * 0.62 + curtain(x, y, 0.745, uShape.x, 3.9) * 0.38;
                // A faint green air hangs between them.
                light += vec3(0.10, 0.26, 0.20) * 0.22 * smoothstep(0.46, 0.66, y) * (1.0 - smoothstep(0.78, 1.0, y));
                gl_FragColor = vec4(light * uShape.z, 0.0);
            }
            """
    }
}
