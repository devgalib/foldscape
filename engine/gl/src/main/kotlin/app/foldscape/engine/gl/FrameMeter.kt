package app.foldscape.engine.gl

import android.util.Log

/**
 * Logs the real frame rate and the time spent per frame every few seconds, for tuning on a device:
 *
 * ```
 * adb shell setprop log.tag.FrameMeter DEBUG
 * adb logcat -s FrameMeter
 * ```
 *
 * It costs nothing beyond one branch per frame while the property is unset.
 */
internal class FrameMeter {
    private var enabled = false
    private var frames = 0
    private var busyNanos = 0L
    private var slowestNanos = 0L
    private var since = 0L

    /** Call whenever drawing resumes. */
    fun reset() {
        enabled = Log.isLoggable(TAG, Log.DEBUG)
        frames = 0
        since = 0L
    }

    /** @param startedAt `System.nanoTime()` from before the frame was drawn. */
    fun frame(startedAt: Long) {
        if (!enabled) return
        val now = System.nanoTime()
        if (since == 0L || frames == 0) {
            since = startedAt
            busyNanos = 0L
            slowestNanos = 0L
        }
        frames++
        busyNanos += now - startedAt
        slowestNanos = maxOf(slowestNanos, now - startedAt)
        val window = now - since
        if (window < WINDOW_NANOS) return
        val fps = frames * 1e9 / window
        Log.d(TAG, "%.1f fps, %.2f ms per frame, slowest %.1f ms".format(fps, busyNanos / 1e6 / frames, slowestNanos / 1e6))
        frames = 0
    }

    private companion object {
        const val TAG = "FrameMeter"
        const val WINDOW_NANOS = 5_000_000_000L
    }
}
