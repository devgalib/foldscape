package app.foldscape.engine.paper.sky

import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.core.clamp01
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Now and then a shooting star. Rare enough to be a small surprise, and almost free. */
class Meteors(
    seed: Int = 13,
) {
    private val random = SeededRandom(seed)
    private var wait = random.range(6f, 14f)
    private var age = Float.MAX_VALUE
    private var fromX = 0f
    private var fromY = 0f
    private var reach = 0f

    /** Direction of flight, in radians. Always downwards. */
    var heading = 0f
        private set

    val falling: Boolean get() = age < LIFE

    /** Where the head is, across the screen in 0..1. */
    var x = 0f
        private set

    /** Its height in 0..1. */
    var y = 0f
        private set

    /** Flares up quickly and burns out slowly. */
    val brightness: Float get() = if (falling) clamp01(age / LIFE * 7f) * (1f - age / LIFE) else 0f

    /** Length of the tail, as a fraction of its longest. */
    val tail: Float get() = if (falling) sin(clamp01(age / LIFE * 1.5f) * PI.toFloat() / 2f) else 0f

    /** @param aspect width of the screen in screen heights */
    fun advance(
        dt: Float,
        aspect: Float,
    ) {
        if (falling) {
            age += dt
        } else {
            wait -= dt
            if (wait > 0f) return
            wait = random.range(18f, 55f)
            begin()
        }
        move(aspect)
    }

    private fun begin() {
        age = 0f
        val left = random.nextFloat() < 0.5f
        val slope = random.range(0.35f, 0.75f)
        heading = if (left) -slope else slope - PI.toFloat()
        fromX = if (left) random.range(0.05f, 0.5f) else random.range(0.5f, 0.95f)
        fromY = random.range(0.78f, 0.97f)
        reach = random.range(0.16f, 0.26f)
    }

    private fun move(aspect: Float) {
        val gone = reach * age / LIFE
        x = fromX + cos(heading) * gone / aspect
        y = fromY + sin(heading) * gone
    }

    private companion object {
        const val LIFE = 0.95f
    }
}
