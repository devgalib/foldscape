package app.foldscape.engine.paper.film

import app.foldscape.engine.core.wrap

/**
 * Knows which drawing is due and how long it stays.
 *
 * A drawing is held for as long as the animator held it. The film runs forwards, then backwards to
 * its beginning, so the figures never leave the screen and no two neighbouring drawings are far apart.
 *
 * @param until seconds of the film to use
 */
class FilmClock(
    film: Film,
    until: Float = Float.MAX_VALUE,
) {
    private val order: IntArray
    private val holds: FloatArray

    /** Seconds from the beginning to the end and back again. */
    val length: Float

    /** Seconds into the loop. */
    var time = 0f
        private set

    var drawing = film.order[0]
        private set

    /** Seconds until the next drawing. */
    var wait = 0f
        private set

    init {
        val starts = film.holds.runningFold(0, Int::plus)
        val last = film.holds.indices.last { starts[it] == 0 || starts[it] < until * film.rate }
        val steps = (0..last) + (last - 1 downTo 1)
        order = IntArray(steps.size) { film.order[steps[it]] }
        // Both turning points rest for a moment, like the end of a movement.
        holds = FloatArray(steps.size) { film.holds[steps[it]] / film.rate.toFloat() + if (steps[it] == 0 || steps[it] == last) REST else 0f }
        length = holds.sum()
    }

    fun seek(seconds: Float) {
        time = wrap(seconds, length)
        // A frame that comes a few milliseconds early still shows what is due.
        var left = wrap(time + EARLY, length)
        var step = 0
        while (step < holds.size - 1 && left >= holds[step]) left -= holds[step++]
        drawing = order[step]
        wait = holds[step] - left + EARLY
    }

    fun advance(seconds: Float) = seek(time + seconds)

    private companion object {
        const val EARLY = 0.009f
        const val REST = 0.3f
    }
}
