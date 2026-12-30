package app.foldscape.engine.paper.actor

import app.foldscape.engine.core.wrap
import app.foldscape.engine.paper.film.Film
import app.foldscape.engine.paper.film.FilmClock
import app.foldscape.engine.paper.render.QuadBuffer
import app.foldscape.engine.theme.ActorSpec
import app.foldscape.engine.theme.ControlId
import app.foldscape.engine.theme.ControlTable

/**
 * Plays a [Film]. It adds no paper to the scene: the renderer draws the film by itself.
 *
 * Between performances it holds the poster, so a film costs nothing until somebody is looking.
 */
class Performer(
    spec: ActorSpec,
    val film: Film,
    controls: ControlTable,
) : Actor(spec, emptyList(), controls) {
    private val script = requireNotNull(spec.film)
    private val clock = FilmClock(film, script.until)
    private val loopSlot = controls.slot(spec.id, ControlId.LOOP)

    /** Seconds of film until it rests on the poster again. */
    private var left = 0f

    /** The first frame of a performance shows its first picture, however long the screen has slept. */
    private var starting = false

    /** Cleared before each frame, and set while the film is switched on. */
    var shown = false

    val id: String get() = spec.id
    val drawing: Int get() = clock.drawing
    val scale: Float get() = size
    private val loops: Boolean get() = controls.read(loopSlot, 1f) >= 0.5f
    private val plays: Boolean get() = shown && speed > 0f && (loops || left > 0f)

    init {
        clock.seek(script.poster)
    }

    /** Plays the film once, from the poster back to the poster. One that is already playing carries on. */
    fun perform() {
        if (left > 0f) return
        left = clock.length
        starting = true
    }

    override fun onDraw(
        out: QuadBuffer,
        frame: ActorFrame,
    ) {
        shown = true
        val step = if (starting) 0f else frame.dt * speed
        starting = false
        if (loops) {
            clock.advance(step)
            // Switched off half way, the couple still finishes the dance.
            left = wrap(script.poster - clock.time, clock.length)
        } else if (left > 0f) {
            left -= step
            if (left > 0f) clock.advance(step) else showPoster()
        }
    }

    /** The colours of the film, with those the user has [chosen] for a tint. */
    fun colors(chosen: (tint: String) -> Int?): IntArray =
        film.colors.copyOf().also { colors -> for (tint in script.tints) chosen(tint.id)?.let { colors[tint.color] = it } }

    /** Rests on the picture that stands for the whole film. */
    fun showPoster() {
        left = 0f
        clock.seek(script.poster)
    }

    /** How long the current picture stays, in real seconds. Infinite while the film rests. */
    fun wait(): Float = if (plays) clock.wait / speed else Float.POSITIVE_INFINITY
}
