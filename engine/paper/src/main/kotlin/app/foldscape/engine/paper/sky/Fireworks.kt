package app.foldscape.engine.paper.sky

import app.foldscape.engine.core.SeededRandom
import kotlin.math.exp

/**
 * Decides when and where shells go up.
 *
 * Only the timing lives here. Where each spark is follows from the age of its shell, so the
 * vertex shader works it out and a whole display costs the CPU a few uniforms per shell.
 */
class Fireworks(
    seed: Int = 77,
) {
    enum class Kind(
        /** Seconds until the last spark is out. */
        val life: Float,
        val sparks: Int,
        /** How quickly air stops the sparks. */
        val drag: Float,
        /** How far they sink, in screen heights per second squared. */
        val gravity: Float,
        /** Seconds of flight that each streak shows. */
        val trail: Float,
    ) {
        /** A round flower of light. */
        PEONY(life = 2.6f, sparks = 150, drag = 2.7f, gravity = 0.012f, trail = 0.24f),

        /** Long golden threads that hang in the air. */
        WILLOW(life = 3.6f, sparks = 110, drag = 1.9f, gravity = 0.017f, trail = 0.75f),

        /** Few, fine and quick. */
        CROSSETTE(life = 1.8f, sparks = 60, drag = 2.4f, gravity = 0.010f, trail = 0.34f),
        ;

        /** Distance from the centre as a fraction of the final radius. */
        fun reach(age: Float): Float = 1f - exp(-drag * maxOf(0f, age))

        fun sink(age: Float): Float = gravity * age * age
    }

    class Shell {
        var kind = Kind.PEONY
            internal set

        /** Centre, across the screen in 0..1 and up it in 0..1. */
        var x = 0.5f
            internal set
        var y = 0.8f
            internal set
        var radius = 0.1f
            internal set

        /** Index into the colours of the display. */
        var color = 0
            internal set
        var turn = 0f
            internal set

        /** Seconds since it burst. Negative while it climbs. */
        var age = Float.MAX_VALUE
            internal set
        val burning: Boolean get() = age < kind.life

        /** 0 on the ground, 1 at the height where it bursts. */
        val climb: Float get() = 1f - (age / RISE) * (age / RISE)
    }

    private val random = SeededRandom(seed)
    val shells = Array(MAX_SHELLS) { Shell() }
    private var untilNext = 0.2f
    private var untilRest = SALVO

    /** 1 is a relaxed evening. Midnight asks for more. */
    var intensity = 1f

    /** True while anything is in the air. */
    val burning: Boolean get() = shells.any(Shell::burning)

    fun advance(dt: Float) {
        for (shell in shells) if (shell.burning) shell.age += dt
        untilNext -= dt
        if (untilNext > 0f) return
        launch(random.range(0.14f, 0.86f), random.range(0.70f, 0.90f))
        untilRest--
        val pause = if (untilRest <= 0) random.range(5f, 9f).also { untilRest = SALVO } else random.range(0.7f, 2.6f)
        untilNext = pause / intensity
    }

    /** Sends one up to burst at the given place, if fewer than [MAX_SHELLS] are in the air. */
    fun launch(
        x: Float,
        y: Float,
    ) {
        val shell = shells.firstOrNull { !it.burning } ?: return
        val pick = random.nextFloat()
        shell.kind =
            if (pick < 0.55f) {
                Kind.PEONY
            } else if (pick < 0.82f) {
                Kind.WILLOW
            } else {
                Kind.CROSSETTE
            }
        shell.x = x
        shell.y = y
        shell.radius = random.range(0.085f, 0.145f)
        shell.color = if (shell.kind == Kind.WILLOW) 0 else random.index(COLORS)
        shell.turn = random.range(0f, 6.28f)
        shell.age = -RISE
    }

    /** Sets up a display that looks good in a still picture. */
    fun pose() {
        for (shell in shells) shell.age = Float.MAX_VALUE
        pose(shells[0], Kind.PEONY, 0.30f, 0.84f, 0.115f, color = 1, age = 0.62f)
        pose(shells[1], Kind.WILLOW, 0.70f, 0.74f, 0.120f, color = 0, age = 1.05f)
        pose(shells[2], Kind.PEONY, 0.34f, 0.64f, 0.080f, color = 3, age = 0.45f)
    }

    private fun pose(
        shell: Shell,
        kind: Kind,
        x: Float,
        y: Float,
        radius: Float,
        color: Int,
        age: Float,
    ) {
        shell.kind = kind
        shell.x = x
        shell.y = y
        shell.radius = radius
        shell.color = color
        shell.age = age
    }

    companion object {
        const val MAX_SHELLS = 5

        /** Seconds from the ground to the burst. */
        const val RISE = 1.15f

        /** Colours a display is made of. The first is the gold that willows use. */
        const val COLORS = 5
        private const val SALVO = 7
    }
}
