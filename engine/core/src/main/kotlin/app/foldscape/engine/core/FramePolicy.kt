package app.foldscape.engine.core

import kotlin.math.ceil

/** What the stage is doing right now, as far as frame pacing is concerned. */
enum class Activity {
    /** Nothing moves. Draw once, then sleep until something changes. */
    STILL,

    /** As [AMBIENT], once nobody has touched the screen for a while. */
    SETTLED,

    /** Leaves, water and passers-by: slow motion that looks smooth at a low rate. */
    AMBIENT,

    /** A swipe, an unfold or a time sweep: the eye tracks it, so it gets the full rate. */
    INTERACTIVE,
}

/** Frame-rate ceilings for one power profile. */
class FrameBudget(
    val settledFps: Int,
    val ambientFps: Int,
    val interactiveFps: Int,
) {
    companion object {
        val SAVER = FrameBudget(settledFps = 15, ambientFps = 20, interactiveFps = 30)
        val BALANCED = FrameBudget(settledFps = 20, ambientFps = 30, interactiveFps = 60)
        val SMOOTH = FrameBudget(settledFps = 60, ambientFps = 60, interactiveFps = 60)
    }
}

/**
 * Decides how often to draw. This is the main battery lever: the cost of a live wallpaper is
 * nearly proportional to the number of frames it submits.
 */
object FramePolicy {
    /** Returned when no further frame is needed. */
    const val ON_DEMAND = 0
    private const val CONSTRAINED_FPS = 15
    private const val MINUTE_MILLIS = 60_000L

    fun targetFps(
        budget: FrameBudget,
        activity: Activity,
        batterySaver: Boolean,
        overheating: Boolean,
    ): Int {
        val constrained = batterySaver || overheating
        return when (activity) {
            Activity.STILL -> ON_DEMAND
            Activity.SETTLED -> if (constrained) minOf(CONSTRAINED_FPS, budget.settledFps) else budget.settledFps
            Activity.AMBIENT -> if (constrained) minOf(CONSTRAINED_FPS, budget.ambientFps) else budget.ambientFps
            Activity.INTERACTIVE -> if (constrained) minOf(30, budget.interactiveFps) else budget.interactiveFps
        }
    }

    /**
     * Rate at which the next frame falls due in [seconds], for pictures that change at their own times.
     *
     * Never below one a second, so that a paper clock still turns.
     */
    fun fpsForWait(seconds: Float): Int = ceil(1f / seconds - 0.05f).toInt().coerceIn(1, 60)

    /** Milliseconds until a clock shows something new. A trifle late, so that it never wakes up too early. */
    fun untilNextMinute(now: Long): Long = MINUTE_MILLIS - now.mod(MINUTE_MILLIS) + 20L

    /**
     * Delay before asking for the next vsync.
     *
     * Every frame is held for the same whole number of refreshes. That never exceeds [targetFps],
     * and an even rhythm looks smoother than a higher rate that alternates between two and three.
     * Aiming half a refresh early lets the display's own vsync do the final alignment, so the
     * thread wakes once per drawn frame instead of once per refresh.
     */
    fun delayMillis(
        targetFps: Int,
        refreshRate: Float,
        elapsedSinceFrameMillis: Long,
    ): Long {
        // The tolerance forgives panels that report 60.2 Hz.
        val refreshes = ceil(refreshRate / targetFps - 0.1f).coerceAtLeast(1f)
        val wake = (refreshes - 0.5f) * 1000f / refreshRate
        return (wake - elapsedSinceFrameMillis).toLong().coerceAtLeast(0L)
    }
}
