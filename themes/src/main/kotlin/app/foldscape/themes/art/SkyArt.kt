package app.foldscape.themes.art

import android.graphics.Path
import android.graphics.RectF
import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.art.Cutout
import app.foldscape.engine.paper.art.blob
import app.foldscape.engine.paper.art.box
import app.foldscape.engine.paper.art.cutout
import app.foldscape.engine.paper.art.disc
import app.foldscape.engine.paper.art.halo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/** Merges overlapping shapes into one outline, so that a cloud is a single piece of paper. */
internal fun Path.union(vararg shapes: Path.() -> Unit) {
    for (shape in shapes) op(Path().apply(shape), Path.Op.UNION)
}

/** Cuts [hole] out of everything drawn so far. */
internal fun Path.punch(hole: Path.() -> Unit) {
    op(Path().apply(hole), Path.Op.DIFFERENCE)
}

internal object SkyArt {
    private const val MOON_RADIUS = 33f

    // The dark plains. Declared before `all`, whose initialiser draws the moon.
    private val SEAS =
        listOf(
            floatArrayOf(-20f, -10f, -15f, -19f, -5f, -22f, -1f, -16f, -6f, -12f, -9f, -4f, -16f, 3f, -22f, 0f),
            floatArrayOf(-3f, -19f, 7f, -22f, 13f, -17f, 10f, -11f, 15f, -8f, 9f, -5f, 2f, -9f, -4f, -12f),
            floatArrayOf(8f, -9f, 17f, -11f, 23f, -4f, 18f, 1f, 21f, 7f, 14f, 9f, 9f, 2f),
            floatArrayOf(-18f, 4f, -10f, 0f, -3f, 5f, -7f, 10f, -12f, 9f, -15f, 14f, -20f, 10f),
            floatArrayOf(-5f, 9f, 2f, 7f, 5f, 12f, 0f, 16f, -6f, 14f),
        )

    val all: List<Cutout> =
        listOf(
            cutout("sun", Ink.SUN, Ink.SUN_RIM, lift = 0.4f) {
                sheet(tone = 0.35f, light = 0.51f, crisp = false) { disc(0f, 0f, 29f) }
                print(tone = 0f, light = 0.54f) { disc(0f, 0f, 26f) }
            },
            halo("sun_halo", 128f, Ink.SUN_GLOW),
            moon(phase = 0.5f),
            cutout("star", Ink.CLOUD, lift = 0f) { print(tone = 0f) { disc(0f, 0f, 8f) } },
            cutout("leaf", Ink.LEAF_2, lift = 0f) {
                print(tone = 0f) { blob(0f, -10f, 4.4f, -3f, 3.6f, 4f, 0f, 10f, -3.6f, 4f, -4.4f, -3f) }
                print(tone = 0f, light = 0.40f) { box(-0.4f, -8f, 0.4f, 8f) }
            },
            cloud("cloud_a", seed = 3, width = 96f, height = 40f),
            cloud("cloud_b", seed = 8, width = 62f, height = 24f),
            cloud("cloud_c", seed = 15, width = 128f, height = 22f),
        )

    /**
     * A bank of vapour: many small billows along a flat base, dissolving downwards.
     *
     * Three offset sheets give it volume. None has an outline, which is what keeps it from looking
     * like a speech bubble.
     */
    private fun cloud(
        id: String,
        seed: Int,
        width: Float,
        height: Float,
    ) = cutout(id, Ink.CLOUD, Ink.CLOUD_SHADE, lift = 0.45f) {
        val random = SeededRandom(seed)

        fun billows(
            count: Int,
            reach: Float,
            rise: Float,
        ): Path.() -> Unit =
            {
                for (i in 0 until count) {
                    // Evenly spread, then nudged: overlapping mounds read as one soft mass.
                    val x = ((i + 0.5f) / count * 2f - 1f) + random.range(-0.5f, 0.5f) / count
                    val crown = (1f - x * x) * height * rise * random.range(0.62f, 1f)
                    val rx = width * reach / count * random.range(1.5f, 2.3f)
                    addOval(RectF(x * width * reach - rx, -crown, x * width * reach + rx, height * 0.34f), Path.Direction.CW)
                }
            }
        sheet(tone = 0.70f, light = 0.50f, crisp = false, dissolve = 0.65f, draw = billows(7, 0.86f, 1f))
        sheet(tone = 0.38f, light = 0.51f, lift = 0.25f, crisp = false, dissolve = 0.65f, draw = billows(8, 1f, 0.66f))
        sheet(tone = 0.08f, light = 0.52f, lift = 0.2f, crisp = false, dissolve = 0.65f, draw = billows(6, 0.72f, 0.40f))
    }

    /** The moon as it looks at [phase]: 0 is new, 0.5 full. */
    fun moon(phase: Float): Cutout =
        cutout("moon", Ink.MOON, Ink.MOON_DARK, lift = 0.4f) {
            sheet(tone = 0.95f, light = 0.5f, crisp = false) { disc(0f, 0f, MOON_RADIUS) }
            // Two passes soften the terminator, as the low sun does on the real moon.
            print(tone = 0.45f) { lit(phase, MOON_RADIUS) }
            print(tone = 0f, light = 0.51f) { lit(phase, MOON_RADIUS, soften = 0.07f) }
            for (sea in SEAS) {
                print(tone = if (isLit(sea[0], phase)) 0.085f else 0.92f, light = 0.492f) {
                    blob(*sea)
                    op(
                        Path().apply { if (isLit(sea[0], phase)) lit(phase, MOON_RADIUS, soften = 0.07f) else disc(0f, 0f, MOON_RADIUS) },
                        Path.Op.INTERSECT,
                    )
                }
            }
        }

    private fun isLit(
        x: Float,
        phase: Float,
    ): Boolean {
        val terminator = cos(2 * PI * phase).toFloat() * MOON_RADIUS
        return if (phase < 0.5f) x > terminator else x < -terminator
    }

    /** Half a disc closed by half an ellipse: the terminator is a circle seen at an angle. */
    private fun Path.lit(
        phase: Float,
        radius: Float,
        soften: Float = 0f,
    ) {
        val bulge = (cos(2 * PI * phase).toFloat() + soften).coerceAtMost(1f)
        val half = (abs(bulge) * radius).coerceAtLeast(0.5f)
        val disc = RectF(-radius, -radius, radius, radius)
        val ellipse = RectF(-half, -radius, half, radius)
        if (phase < 0.5f) {
            arcTo(disc, -90f, 180f, true)
            arcTo(ellipse, 90f, if (bulge > 0f) -180f else 180f, false)
        } else {
            arcTo(disc, -90f, -180f, true)
            arcTo(ellipse, 90f, if (bulge > 0f) 180f else -180f, false)
        }
        close()
    }
}
