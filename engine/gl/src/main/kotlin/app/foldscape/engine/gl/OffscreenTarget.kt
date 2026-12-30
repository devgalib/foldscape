package app.foldscape.engine.gl

import android.graphics.Bitmap
import android.graphics.Matrix
import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Renders single frames to bitmaps. Used for theme thumbnails and for visual tests. */
object OffscreenTarget {
    /** Creates a context, lets [draw] paint into it, reads the result back and cleans up. */
    fun render(
        width: Int,
        height: Int,
        draw: () -> Unit,
    ): Bitmap = Session(width, height).use { it.picture(draw) }

    /**
     * Lets [draw] paint a picture beside the surface of the current context, which stays as it is.
     *
     * The caller sets the viewport. Returns null if the driver cannot do it.
     */
    fun capture(
        width: Int,
        height: Int,
        draw: () -> Unit,
    ): Bitmap? {
        val canvas = GlTexture.empty(width, height)
        val frame = IntArray(1).also { GLES20.glGenFramebuffers(1, it, 0) }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, frame[0])
        canvas.attach()
        try {
            if (GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER) != GLES20.GL_FRAMEBUFFER_COMPLETE) return null
            draw()
            return read(width, height)
        } finally {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
            GLES20.glDeleteFramebuffers(1, frame, 0)
            canvas.release()
        }
    }

    /** A context that stays open for several pictures of one size. Stick to one thread. */
    class Session(
        private val width: Int,
        private val height: Int,
    ) : AutoCloseable {
        private val egl = EglCore()
        private val surface = egl.createPbufferSurface(width, height)

        init {
            egl.makeCurrent(surface)
        }

        fun picture(draw: () -> Unit): Bitmap {
            draw()
            return read(width, height)
        }

        override fun close() {
            egl.destroySurface(surface)
            egl.release()
        }
    }

    private fun read(
        width: Int,
        height: Int,
    ): Bitmap {
        val pixels = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
        GLES20.glReadPixels(0, 0, width, height, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, pixels)
        // The scene is opaque, but blending can leave the framebuffer's alpha below one.
        for (i in 3 until pixels.capacity() step 4) pixels.put(i, 0xFF.toByte())
        val raw = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        raw.copyPixelsFromBuffer(pixels)
        // GL rows run bottom to top.
        return Bitmap.createBitmap(raw, 0, 0, width, height, Matrix().apply { postScale(1f, -1f) }, false)
    }
}
