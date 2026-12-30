package app.foldscape.engine.gl

import android.opengl.EGLSurface
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.Choreographer
import android.view.Surface
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * A GL thread that sleeps whenever it can.
 *
 * `GLSurfaceView` offers only "continuous" and "on demand". A wallpaper needs what lies between:
 * after each frame the renderer states the rate it wants, and the thread arms a single delayed
 * vsync callback for it. At 24 fps on a 120 Hz panel that is 24 wake-ups a second, not 120.
 * While hidden there are none at all.
 *
 * Public methods may be called from any thread.
 */
class RenderLoop(
    name: String,
    private val renderer: FrameRenderer,
    /** Current refresh rate of the display, in hertz. */
    private val refreshRate: () -> Float,
    /** Delay before the next vsync request, given target fps, refresh rate and elapsed millis. */
    private val pacing: (Int, Float, Long) -> Long,
) {
    private val thread = HandlerThread(name, Process.THREAD_PRIORITY_DISPLAY).apply { start() }
    private val handler = Handler(thread.looper)

    // Everything below is confined to the render thread.
    private lateinit var choreographer: Choreographer
    private var egl: EglCore? = null
    private var window: Surface? = null
    private var target: EGLSurface? = null
    private var width = 0
    private var height = 0
    private var visible = false
    private var scheduled = false
    private val meter = FrameMeter()
    private val frameCallback = Choreographer.FrameCallback(::onVsync)
    private val farewell = Runnable(::leave)

    init {
        handler.post { choreographer = Choreographer.getInstance() }
    }

    fun setSurface(
        surface: Surface,
        width: Int,
        height: Int,
    ) {
        handler.post {
            handler.removeCallbacks(farewell)
            if (window !== surface) releaseTarget()
            window = surface
            this.width = width
            this.height = height
            guarded { ensureTarget() }
            schedule(0L)
        }
    }

    /**
     * Blocks until the thread has let go of the surface, as `surfaceDestroyed` requires.
     *
     * A new surface usually follows soon, so the artwork is kept for a minute. After that its
     * memory is worth more than a quick return.
     */
    fun clearSurface() =
        runBlocking {
            releaseTarget()
            window = null
            handler.postDelayed(farewell, KEEP_MILLIS)
        }

    fun setVisible(value: Boolean) {
        handler.post {
            visible = value
            if (value) {
                meter.reset()
                // Also recovers from a context that was dropped after a driver failure.
                if (target == null) guarded { ensureTarget() }
                schedule(0L)
            } else {
                cancel()
                if (target != null) guarded { renderer.onHidden() }
            }
        }
    }

    /** Draws soon, even if the renderer had gone to sleep. */
    fun requestFrame() {
        handler.post {
            cancel()
            schedule(0L)
        }
    }

    /** Runs [action] on the render thread, ordered with frames. */
    fun post(action: () -> Unit) {
        handler.post(action)
    }

    /** Stops the thread and frees the context. The loop cannot be used afterwards. */
    fun release() {
        runBlocking {
            cancel()
            handler.removeCallbacks(farewell)
            destroyContext()
            window = null
        }
        thread.quitSafely()
    }

    private fun onVsync(frameTimeNanos: Long) {
        scheduled = false
        if (!visible || target == null) return
        guarded {
            val startedAt = System.nanoTime()
            val fps = renderer.onDrawFrame(frameTimeNanos)
            if (egl?.swapBuffers(requireNotNull(target)) == false) {
                Log.w(TAG, "surface lost, rebuilding the context")
                destroyContext()
                ensureTarget()
                schedule(0L)
            } else if (fps > 0) {
                meter.frame(startedAt)
                val elapsed = SystemClock.uptimeMillis() - frameTimeNanos / 1_000_000L
                schedule(pacing(fps, refreshRate(), elapsed.coerceAtLeast(0L)))
            } else if (renderer.napMillis < Long.MAX_VALUE) {
                schedule(renderer.napMillis)
            }
        }
    }

    private fun schedule(delayMillis: Long) {
        if (scheduled || !visible || target == null) return
        scheduled = true
        choreographer.postFrameCallbackDelayed(frameCallback, delayMillis)
    }

    private fun cancel() {
        choreographer.removeFrameCallback(frameCallback)
        scheduled = false
    }

    private fun ensureTarget() {
        val surface = window?.takeIf { it.isValid } ?: return
        val core = egl
        if (core != null && target != null) {
            renderer.onSurfaceChanged(width, height)
            return
        }
        val active = core ?: EglCore().also { egl = it }
        val created = active.createWindowSurface(surface)
        target = created
        active.makeCurrent(created)
        if (core == null) {
            if (renderer.onFirstLight(width, height)) active.swapBuffers(created)
            renderer.onContextCreated()
        }
        renderer.onSurfaceChanged(width, height)
    }

    private fun releaseTarget() {
        cancel()
        target?.let { egl?.destroySurface(it) }
        target = null
    }

    private fun destroyContext() {
        if (egl != null && target != null) renderer.onContextDestroyed()
        releaseTarget()
        egl?.release()
        egl = null
    }

    /** Nobody came back for the picture. GL objects can only be freed in front of some surface, so a tiny one stands in. */
    private fun leave() {
        val core = egl ?: return
        if (target != null) return
        guarded {
            target = core.createPbufferSurface(1, 1).also(core::makeCurrent)
            destroyContext()
        }
    }

    /**
     * A driver failure must not take the home screen down with it. The context is dropped and the
     * next surface or visibility change starts again from scratch.
     */
    private inline fun guarded(block: () -> Unit) {
        try {
            block()
        } catch (error: EglException) {
            Log.e(TAG, "EGL failure, dropping the context", error)
            destroyContext()
        }
    }

    private fun runBlocking(block: () -> Unit) {
        val done = CountDownLatch(1)
        val posted =
            handler.post {
                try {
                    block()
                } finally {
                    done.countDown()
                }
            }
        if (posted) done.await(BLOCK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    }

    private companion object {
        const val TAG = "RenderLoop"
        const val BLOCK_TIMEOUT_SECONDS = 2L
        const val KEEP_MILLIS = 60_000L
    }
}
