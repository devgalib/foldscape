package app.foldscape.wallpaper

import app.foldscape.engine.core.smoothstep

/**
 * Lets a scene run down like a swing when nobody is there, and start again when somebody is.
 *
 * A scene at rest needs no frames at all, which is the only way for moving pictures to cost nothing.
 */
internal class Pace {
    private var value = 1f
    private var alone = 0f

    /** Multiplies the speed of everything that moves. */
    val speed: Float get() = smoothstep(0f, 1f, value)
    val isStopped: Boolean get() = value == 0f

    /** Somebody is watching: it moves at least as long as it takes to be left alone again. */
    fun wake() {
        alone = 0f
    }

    /** @param mayRest whether the user wants this, and nothing in the air is worth waiting for */
    fun advance(
        dt: Float,
        mayRest: Boolean,
    ) {
        alone += dt
        val slower = mayRest && alone > PATIENCE_SECONDS
        value = (value + if (slower) -dt / SLOW_DOWN_SECONDS else dt / SPEED_UP_SECONDS).coerceIn(0f, 1f)
    }

    private companion object {
        const val PATIENCE_SECONDS = 10f
        const val SLOW_DOWN_SECONDS = 4f
        const val SPEED_UP_SECONDS = 0.8f
    }
}
