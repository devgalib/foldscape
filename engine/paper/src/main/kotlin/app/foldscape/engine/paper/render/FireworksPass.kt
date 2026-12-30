package app.foldscape.engine.paper.render

import android.opengl.GLES20
import app.foldscape.engine.core.clamp01
import app.foldscape.engine.core.lerp
import app.foldscape.engine.gl.GlProgram
import app.foldscape.engine.paper.art.Sprite
import app.foldscape.engine.paper.sky.Fireworks
import kotlin.math.exp

/** Draws [Fireworks] behind the hills, with the particle field that also serves rain and stars. */
internal class FireworksPass {
    private val program = GlProgram(Shaders.SPARK_VERTEX, Shaders.PAPER_FRAGMENT, Shaders.PARTICLE_ATTRIBUTES)
    private val place = program.uniform("uPlace")
    private val shape = program.uniform("uShape")
    private val motion = program.uniform("uMotion")
    private val sink = program.uniform("uSink")
    private val region = program.uniform("uRegion")
    private val color = program.uniform("uColor")
    private val grainStrength = program.uniform("uGrainStrength")

    init {
        program.use()
        GLES20.glUniform1i(program.uniform("uAtlas"), 0)
        GLES20.glUniform1i(program.uniform("uGrain"), 1)
    }

    /** Makes this the current program. The caller binds the particle field. */
    fun begin(
        glint: Sprite,
        aspect: Float,
    ) {
        program.use()
        GLES20.glUniform1f(grainStrength, 0f)
        GLES20.glUniform4f(region, glint.u0, glint.v0, glint.u1, glint.v1)
        this.aspect = aspect
    }

    private var aspect = 1f

    fun draw(
        shell: Fireworks.Shell,
        strength: Float,
    ) {
        GLES20.glUniform4f(place, shell.x * aspect, shell.y, aspect, shell.turn)
        if (shell.age < 0f) {
            val climb = shell.climb
            GLES20.glUniform4f(shape, 0f, 0.0022f, 0f, 0f)
            GLES20.glUniform4f(motion, lerp(GROUND, shell.y, climb), 0f, 0.05f * (1.15f - climb), RISING)
            GLES20.glUniform4f(color, 0.96f, 0.80f, 0.52f, strength * 0.7f)
            drawQuads(0, 22)
            return
        }
        val kind = shell.kind
        val age = shell.age
        val tint = shell.color * 3
        // The flash lights up the haze around it for a moment.
        val flash = exp(-3.2f * age)
        if (flash > 0.03f) {
            GLES20.glUniform4f(shape, shell.radius * 2.6f, 0f, 0f, 0f)
            GLES20.glUniform4f(motion, 0f, 0f, 0f, GLOWING)
            GLES20.glUniform4f(color, COLORS[tint], COLORS[tint + 1], COLORS[tint + 2], strength * 0.30f * flash)
            drawQuads(0, 1)
        }
        val before = maxOf(0f, age - kind.trail)
        val left = clamp01(1f - age / kind.life)
        GLES20.glUniform4f(shape, shell.radius, 0.0023f + 0.0012f * flash, left, 0f)
        GLES20.glUniform4f(motion, kind.reach(age), kind.reach(before), age, BURSTING)
        GLES20.glUniform2f(sink, kind.sink(age), kind.sink(before))
        // White-hot at first, then the colour of the salt that burns.
        val heat = exp(-5f * age)
        GLES20.glUniform4f(
            color,
            lerp(COLORS[tint], 1f, heat),
            lerp(COLORS[tint + 1], 0.97f, heat),
            lerp(COLORS[tint + 2], 0.90f, heat),
            strength,
        )
        drawQuads((shell.turn * 40f).toInt(), kind.sparks)
    }

    fun release() = program.release()

    private companion object {
        const val BURSTING = 0f
        const val RISING = 1f
        const val GLOWING = 2f
        const val GROUND = 0.34f

        /** Gold, rose, ivory, sage and pale blue: the muted colours of old fireworks prints. */
        val COLORS =
            floatArrayOf(
                1.00f,
                0.72f,
                0.36f,
                0.98f,
                0.44f,
                0.38f,
                1.00f,
                0.90f,
                0.70f,
                0.42f,
                0.84f,
                0.66f,
                0.46f,
                0.64f,
                1.00f,
            )
    }
}
