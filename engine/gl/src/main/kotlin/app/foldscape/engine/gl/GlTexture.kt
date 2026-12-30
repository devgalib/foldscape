package app.foldscape.engine.gl

import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLUtils
import java.nio.ByteBuffer

/** A 2D texture owned by the current context. */
class GlTexture private constructor(
    val width: Int,
    val height: Int,
) {
    private val handle: Int = IntArray(1).also { GLES20.glGenTextures(1, it, 0) }[0]

    fun bind(unit: Int) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, handle)
    }

    /** Replaces the contents without reallocating. The size must match. */
    fun update(rgba: ByteBuffer) {
        bind(0)
        GLES20.glTexSubImage2D(
            GLES20.GL_TEXTURE_2D,
            0,
            0,
            0,
            width,
            height,
            GLES20.GL_RGBA,
            GLES20.GL_UNSIGNED_BYTE,
            rgba,
        )
    }

    /** Makes this texture the canvas of the current framebuffer. */
    fun attach() = GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, handle, 0)

    fun release() = GLES20.glDeleteTextures(1, intArrayOf(handle), 0)

    companion object {
        /** Artwork baked at exactly the size it is drawn, so it needs no mipmaps. */
        fun rgba(
            width: Int,
            height: Int,
            pixels: ByteBuffer?,
        ): GlTexture =
            GlTexture(width, height).apply {
                bind(0)
                parameters(GLES20.GL_LINEAR, GLES20.GL_CLAMP_TO_EDGE)
                GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 4)
                GLES20.glTexImage2D(
                    GLES20.GL_TEXTURE_2D,
                    0,
                    GLES20.GL_RGBA,
                    width,
                    height,
                    0,
                    GLES20.GL_RGBA,
                    GLES20.GL_UNSIGNED_BYTE,
                    pixels,
                )
            }

        /** Something to paint on. */
        fun empty(
            width: Int,
            height: Int,
        ): GlTexture = rgba(width, height, null)

        fun of(picture: Bitmap): GlTexture =
            GlTexture(picture.width, picture.height).apply {
                bind(0)
                parameters(GLES20.GL_LINEAR, GLES20.GL_CLAMP_TO_EDGE)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, picture, 0)
            }

        /** A single-channel repeating tile. [size] must be a power of two on ES 2.0. */
        fun tile(
            size: Int,
            luminance: ByteBuffer,
        ): GlTexture =
            GlTexture(size, size).apply {
                bind(0)
                parameters(GLES20.GL_LINEAR_MIPMAP_NEAREST, GLES20.GL_REPEAT)
                GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
                GLES20.glTexImage2D(
                    GLES20.GL_TEXTURE_2D,
                    0,
                    GLES20.GL_LUMINANCE,
                    size,
                    size,
                    0,
                    GLES20.GL_LUMINANCE,
                    GLES20.GL_UNSIGNED_BYTE,
                    luminance,
                )
                GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            }

        fun maxSize(): Int = IntArray(1).also { GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, it, 0) }[0]

        private fun parameters(
            minFilter: Int,
            wrap: Int,
        ) {
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, minFilter)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        }
    }
}
