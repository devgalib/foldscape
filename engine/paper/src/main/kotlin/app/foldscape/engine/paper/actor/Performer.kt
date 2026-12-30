package app.foldscape.engine.paper.actor

import app.foldscape.engine.paper.film.Film
import app.foldscape.engine.paper.film.FilmClock
import app.foldscape.engine.paper.render.QuadBuffer
import app.foldscape.engine.theme.ActorSpec
import app.foldscape.engine.theme.ControlTable

/** Plays a [Film] for as long as somebody can see it. It adds no paper to the scene: the renderer draws the film by itself. */
class Performer(
    spec: ActorSpec,
    val film: Film,
    controls: ControlTable,
) : Actor(spec, emptyList(), controls) {
    private val script = requireNotNull(spec.film)
    private val clock = FilmClock(film, script.until)

    /** Cleared before each frame, and set while the film is switched on. */
    var shown = false

    val id: String get() = spec.id
    val drawing: Int get() = clock.drawing
    val scale: Float get() = size

    init {
        showPoster()
    }

    override fun onDraw(
        out: QuadBuffer,
        frame: ActorFrame,
    ) {
        shown = true
        clock.advance(frame.dt * speed)
    }

    /** The colours of the film, with those the user has [chosen] for a tint. */
    fun colors(chosen: (tint: String) -> Int?): IntArray =
        film.colors.copyOf().also { colors ->
            for (tint in script.tints) {
                val index = tint.color ?: continue
                chosen(tint.id)?.let { colors[index] = it }
            }
        }

    /** The colour the user has [chosen] for everything around the figures, if any. */
    fun scenery(chosen: (tint: String) -> Int?): Int? = script.tints.firstOrNull { it.color == null }?.let { chosen(it.id) }

    /** Goes to the picture that stands for the whole film. */
    fun showPoster() = clock.seek(script.poster)

    /** How long the current picture stays, in real seconds. Infinite while the film does not move. */
    fun wait(): Float = if (shown && speed > 0f) clock.wait / speed else Float.POSITIVE_INFINITY
}
