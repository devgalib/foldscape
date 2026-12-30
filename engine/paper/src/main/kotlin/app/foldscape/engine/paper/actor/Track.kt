package app.foldscape.engine.paper.actor

import app.foldscape.engine.core.SeededRandom

/**
 * Horizontal positions of a group that crosses the screen and re-enters on the other side.
 *
 * Positions advance step by step rather than being computed from elapsed time. A speed slider
 * can then change the pace mid-stride without anything jumping.
 */
class Track(
    private val capacity: Int,
    random: SeededRandom,
) {
    private val positions = FloatArray(capacity)
    private val jitter = FloatArray(capacity) { random.range(-0.32f, 0.32f) }
    private var placedCount = 0
    private var placedSpan = 0f

    /** Spreads [count] individuals along [span], again only when either changes. */
    fun arrange(
        count: Int,
        span: Float,
    ) {
        val wanted = count.coerceAtMost(capacity)
        if (wanted == placedCount && span == placedSpan) return
        for (i in 0 until wanted) positions[i] = (i + 0.5f + jitter[i]) / wanted * span
        placedCount = wanted
        placedSpan = span
    }

    fun advance(
        index: Int,
        distance: Float,
    ): Float {
        var x = positions[index] + distance
        if (x >= placedSpan) {
            x -= placedSpan
        } else if (x < 0f) {
            x += placedSpan
        }
        // A very long pause can exceed one whole lap.
        if (x < 0f || x >= placedSpan) x = 0f
        positions[index] = x
        return x
    }
}
