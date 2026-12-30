package app.foldscape.engine.gl

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.view.Surface

/** Raised when the driver refuses an EGL call. Carries the EGL error code for bug reports. */
class EglException(
    operation: String,
) : RuntimeException("$operation failed: 0x${Integer.toHexString(EGL14.eglGetError())}")

/**
 * One OpenGL ES 2.0 context without depth, stencil or multisampling.
 *
 * ES 2.0 is guaranteed on every device that can install the app, and paper layers are painted
 * back to front, so none of the optional buffers would earn their memory.
 */
class EglCore {
    private val display: EGLDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
    private val config: EGLConfig
    private val context: EGLContext

    init {
        val version = IntArray(2)
        if (!EGL14.eglInitialize(display, version, 0, version, 1)) throw EglException("eglInitialize")
        config = chooseConfig()
        val attributes = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, attributes, 0)
        if (context == EGL14.EGL_NO_CONTEXT) throw EglException("eglCreateContext")
    }

    fun createWindowSurface(surface: Surface): EGLSurface {
        val result = EGL14.eglCreateWindowSurface(display, config, surface, intArrayOf(EGL14.EGL_NONE), 0)
        if (result == null || result == EGL14.EGL_NO_SURFACE) throw EglException("eglCreateWindowSurface")
        return result
    }

    fun createPbufferSurface(
        width: Int,
        height: Int,
    ): EGLSurface {
        val attributes = intArrayOf(EGL14.EGL_WIDTH, width, EGL14.EGL_HEIGHT, height, EGL14.EGL_NONE)
        val result = EGL14.eglCreatePbufferSurface(display, config, attributes, 0)
        if (result == null || result == EGL14.EGL_NO_SURFACE) throw EglException("eglCreatePbufferSurface")
        return result
    }

    fun makeCurrent(surface: EGLSurface) {
        if (!EGL14.eglMakeCurrent(display, surface, surface, context)) throw EglException("eglMakeCurrent")
    }

    /** @return false when the surface or context was lost and must be rebuilt. */
    fun swapBuffers(surface: EGLSurface): Boolean = EGL14.eglSwapBuffers(display, surface)

    fun destroySurface(surface: EGLSurface) {
        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        EGL14.eglDestroySurface(display, surface)
    }

    /**
     * Destroys the context but not the display connection.
     *
     * The default display is shared with every other EGL user in the process, including the
     * toolkit's own renderer, so terminating it here would break them.
     */
    fun release() {
        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        EGL14.eglDestroyContext(display, context)
        EGL14.eglReleaseThread()
    }

    private fun chooseConfig(): EGLConfig {
        val attributes =
            intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE,
                EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE,
                EGL14.EGL_WINDOW_BIT or EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_RED_SIZE,
                8,
                EGL14.EGL_GREEN_SIZE,
                8,
                EGL14.EGL_BLUE_SIZE,
                8,
                EGL14.EGL_NONE,
            )
        val configs = arrayOfNulls<EGLConfig>(1)
        val count = IntArray(1)
        if (!EGL14.eglChooseConfig(display, attributes, 0, configs, 0, 1, count, 0) || count[0] == 0) {
            throw EglException("eglChooseConfig")
        }
        return requireNotNull(configs[0])
    }
}
