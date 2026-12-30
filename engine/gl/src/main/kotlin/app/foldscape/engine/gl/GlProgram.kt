package app.foldscape.engine.gl

import android.opengl.GLES20

/** A linked shader program. Locations are looked up once, by the owner, after linking. */
class GlProgram(
    vertexSource: String,
    fragmentSource: String,
    /** Bound to locations 0, 1, 2... in this order, so programs can share a vertex layout. */
    attributes: List<String>,
) {
    private val handle: Int = GLES20.glCreateProgram()

    init {
        val vertex = compile(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fragment = compile(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        GLES20.glAttachShader(handle, vertex)
        GLES20.glAttachShader(handle, fragment)
        attributes.forEachIndexed { location, name -> GLES20.glBindAttribLocation(handle, location, name) }
        GLES20.glLinkProgram(handle)
        val status = IntArray(1)
        GLES20.glGetProgramiv(handle, GLES20.GL_LINK_STATUS, status, 0)
        check(status[0] == GLES20.GL_TRUE) { "link failed: ${GLES20.glGetProgramInfoLog(handle)}" }
        // The program keeps the compiled code. The shader objects are no longer needed.
        GLES20.glDeleteShader(vertex)
        GLES20.glDeleteShader(fragment)
    }

    fun use() = GLES20.glUseProgram(handle)

    fun uniform(name: String): Int = GLES20.glGetUniformLocation(handle, name)

    fun release() = GLES20.glDeleteProgram(handle)

    private fun compile(
        type: Int,
        source: String,
    ): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        check(status[0] == GLES20.GL_TRUE) { "compile failed: ${GLES20.glGetShaderInfoLog(shader)}" }
        return shader
    }
}
