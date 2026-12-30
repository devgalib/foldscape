package app.foldscape.themes.art

import android.graphics.Path
import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.art.Cutout
import app.foldscape.engine.paper.art.CutoutBuilder
import app.foldscape.engine.paper.art.cutout
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Plants grown from a seed.
 *
 * Hand-drawn trees tend towards icons: symmetrical, smooth and all alike. Growing them from a
 * few botanical rules gives the irregular silhouettes that make a wood look like a wood, and a
 * new individual costs one line.
 */
internal object Botany {
    val all: List<Cutout> =
        listOf(
            conifer("spruce_a", seed = 3, height = 176f, width = 33f, tiers = 21),
            conifer("spruce_b", seed = 11, height = 150f, width = 29f, tiers = 18),
            conifer("spruce_c", seed = 27, height = 196f, width = 30f, tiers = 24),
            broadleaf("oak", seed = 5, height = 150f, spreadX = 50f, spreadY = 48f),
            broadleaf("maple", seed = 17, height = 164f, spreadX = 41f, spreadY = 57f),
            broadleaf("birch", seed = 23, height = 170f, spreadX = 29f, spreadY = 61f, slender = true),
            shrub("shrub_a", seed = 8, width = 34f, height = 26f),
            shrub("shrub_b", seed = 19, width = 23f, height = 19f),
            grass("grass_a", seed = 2, blades = 26, height = 38f, width = 24f),
            grass("grass_b", seed = 13, blades = 20, height = 27f, width = 30f),
            meadow("meadow", seed = 6),
            reeds("reeds", seed = 4),
            agave("agave", seed = 9),
            saguaro("saguaro"),
        )

    /** Drooping boughs, longer towards the base, each one a little different. */
    private fun conifer(
        id: String,
        seed: Int,
        height: Float,
        width: Float,
        tiers: Int,
    ) = cutout(id, Ink.PINE, Ink.TRUNK, lift = 0.6f) {
        val random = SeededRandom(seed)
        val left = boughs(random, height, width, tiers, -1f)
        val right = boughs(random, height, width, tiers, 1f)
        sheet(tone = 0.9f, crisp = false) { taper(0f, 6f, 0f, -height * 0.3f, 3f, 1.6f) }
        sheet(light = 0.55f, foot = 0.43f, crisp = false) {
            moveTo(0f, -height)
            for (point in right) lineTo(point.first, point.second)
            for (point in left.asReversed()) lineTo(point.first, point.second)
            close()
        }
        // The side away from the light, with an uneven inner edge.
        print(tone = 0f, light = 0.46f, foot = 0.35f) {
            moveTo(0f, -height)
            for (point in right) lineTo(point.first, point.second)
            for (i in right.indices.reversed() step 2) {
                lineTo(right[i].first * random.range(-0.05f, 0.34f), right[i].second - 2f)
            }
            close()
        }
    }

    private fun boughs(
        random: SeededRandom,
        height: Float,
        width: Float,
        tiers: Int,
        side: Float,
    ): List<Pair<Float, Float>> {
        val points = ArrayList<Pair<Float, Float>>()
        for (i in 1..tiers) {
            val t = (i - 0.4f * random.nextFloat()) / tiers
            val y = -height + t * height * 0.93f
            val reach = 1.2f + width * t.pow(0.9f) * random.range(0.72f, 1.06f)
            points += side * reach to y + reach * 0.20f
            points += side * reach * random.range(0.40f, 0.62f) to y + reach * 0.10f
        }
        return points
    }

    /** A branching trunk under three drifts of leaves, lit from the upper left. */
    private fun broadleaf(
        id: String,
        seed: Int,
        height: Float,
        spreadX: Float,
        spreadY: Float,
        slender: Boolean = false,
    ) = cutout(id, Ink.LEAF_1, if (slender) Ink.WALL else Ink.TRUNK, lift = 0.65f) {
        val random = SeededRandom(seed)
        val top = -height + spreadY
        val girth = if (slender) 2.3f else 4.2f

        fun canopy(
            count: Int,
            scale: Float,
            dx: Float,
            dy: Float,
            small: Float,
            large: Float,
        ): Path.() -> Unit =
            {
                repeat(count) {
                    val angle = random.nextFloat() * 2f * PI.toFloat()
                    val radius = sqrt(random.nextFloat()) * scale
                    clump(random, dx + cos(angle) * radius * spreadX, top + dy + sin(angle) * radius * spreadY, random.range(small, large))
                }
            }
        val leaf = if (slender) 0.75f else 1f
        sheet(light = 0.40f, foot = 0.33f, crisp = false, draw = canopy(74, 0.94f, 1.5f, 3f, 5f * leaf, 11f * leaf))
        sheet(tone = 1f, light = if (slender) 0.5f else 0.47f, foot = 0.42f, lift = 0.3f, crisp = false) {
            taper(0f, 6f, 0f, top - spreadY * 0.15f, girth, girth * 0.35f)
            repeat(7) { i ->
                val side = if (i % 2 == 0) 1f else -1f
                val y = top + spreadY * (0.72f - 0.17f * i)
                taper(0f, y, side * spreadX * random.range(0.4f, 0.68f), y - spreadY * random.range(0.3f, 0.46f), girth * 0.42f, 0.5f)
            }
        }
        sheet(light = 0.49f, foot = 0.41f, lift = 0.5f, crisp = false, draw = canopy(58, 0.88f, -1.5f, -2f, 3.6f * leaf, 9f * leaf))
        sheet(
            light = 0.57f,
            foot = 0.48f,
            lift = 0.35f,
            crisp = false,
            draw =
                canopy(
                    40,
                    0.66f,
                    -spreadX * 0.16f,
                    -spreadY * 0.18f,
                    2.6f * leaf,
                    7f * leaf,
                ),
        )
        // Single leaves break up the outline.
        print(tone = 0f, light = 0.45f) {
            repeat(46) {
                val angle = random.nextFloat() * 2f * PI.toFloat()
                val radius = random.range(0.94f, 1.12f)
                clump(random, cos(angle) * radius * spreadX, top + sin(angle) * radius * spreadY, random.range(1.1f, 2.4f))
            }
        }
    }

    private fun shrub(
        id: String,
        seed: Int,
        width: Float,
        height: Float,
    ) = cutout(id, Ink.LEAF_1, Ink.TRUNK, lift = 0.5f) {
        val random = SeededRandom(seed)

        fun mound(
            count: Int,
            scale: Float,
            dx: Float,
            size: Float,
        ): Path.() -> Unit =
            {
                repeat(count) {
                    val x = random.range(-1f, 1f)
                    val crown = sqrt(1f - x * x) * height * scale
                    clump(random, dx + x * width * scale, -random.nextFloat() * crown, random.range(0.55f, 1.1f) * size)
                }
            }
        sheet(light = 0.42f, foot = 0.34f, crisp = false, dissolve = 0.2f, draw = mound(52, 1f, 0f, 6f))
        sheet(light = 0.51f, foot = 0.42f, lift = 0.4f, crisp = false, dissolve = 0.15f, draw = mound(36, 0.82f, -2f, 4.6f))
        sheet(light = 0.58f, foot = 0.49f, lift = 0.3f, crisp = false, draw = mound(22, 0.6f, -5f, 3.4f))
    }

    private fun grass(
        id: String,
        seed: Int,
        blades: Int,
        height: Float,
        width: Float,
    ) = cutout(id, Ink.LEAF_1, Ink.LEAF_2, lift = 0.35f) {
        val random = SeededRandom(seed)
        for (row in 0 until 2) {
            sheet(tone = row * 0.55f, light = 0.56f, foot = 0.38f, lift = 0.6f, crisp = false, dissolve = 0.24f) {
                repeat(blades / 2) { blade(random, width, height, 1.1f) }
            }
        }
    }

    /** Fine grasses with small seed heads and a few pale flowers. */
    private fun meadow(
        id: String,
        seed: Int,
    ) = cutout(id, Ink.LEAF_1, Ink.ACCENT_2, lift = 0.35f) {
        val random = SeededRandom(seed)
        val heads = ArrayList<Pair<Float, Float>>()
        sheet(light = 0.55f, foot = 0.38f, crisp = false, dissolve = 0.18f) {
            repeat(16) { blade(random, 26f, 30f, 1f) }
            repeat(9) {
                val x = random.range(-20f, 20f)
                val tipX = x + random.range(-9f, 9f)
                val tipY = -random.range(28f, 50f)
                taper(x, 5f, tipX, tipY, 0.6f, 0.35f)
                heads += tipX to tipY
            }
        }
        print(tone = 0.8f, light = 0.55f) { for ((x, y) in heads) clump(random, x, y, random.range(1.3f, 2.5f)) }
    }

    private fun reeds(
        id: String,
        seed: Int,
    ) = cutout(id, Ink.LEAF_1, Ink.WOOD, lift = 0.35f) {
        val random = SeededRandom(seed)
        val heads = ArrayList<Pair<Float, Float>>()
        sheet(light = 0.54f, foot = 0.38f, crisp = false, dissolve = 0.12f) {
            repeat(15) { blade(random, 20f, 52f, 1.1f) }
            repeat(7) {
                val x = random.range(-15f, 15f)
                val tipX = x + random.range(-7f, 7f)
                val tipY = -random.range(48f, 86f)
                taper(x, 5f, tipX, tipY, 0.7f, 0.4f)
                heads += tipX to tipY
            }
        }
        sheet(tone = 1f, light = 0.5f, foot = 0.42f, lift = 0.4f, crisp = false) {
            for ((x, y) in heads) addRoundRect(x - 1.5f, y - 5f, x + 1.5f, y + 9f, 1.5f, 1.5f, Path.Direction.CW)
        }
    }

    private fun agave(
        id: String,
        seed: Int,
    ) = cutout(id, Ink.LEAF_1, Ink.LEAF_2, lift = 0.4f) {
        val random = SeededRandom(seed)
        for (row in 0 until 3) {
            sheet(
                tone = row * 0.3f,
                light = 0.54f + row * 0.02f,
                foot = 0.36f + row * 0.03f,
                lift = 0.6f,
                crisp = false,
                dissolve = 0.16f,
            ) {
                val count = 11 - row * 2
                for (i in 0 until count) {
                    val lean = (i / (count - 1f) * 2f - 1f) * (1.25f - row * 0.18f) + random.range(-0.08f, 0.08f)
                    val length = (34f - row * 5f) * random.range(0.82f, 1.08f)
                    taper(lean * 4f, 4f, sin(lean) * length, -cos(lean) * length, 2.5f, 0.2f)
                }
            }
        }
    }

    private fun saguaro(id: String) =
        cutout(id, Ink.PINE, Ink.LEAF_2, lift = 0.5f) {
            limb(-6f, -46f, -21f, -52f, -21.5f, -84f, 4.4f)
            limb(5f, -58f, 19f, -63f, 19.5f, -104f, 4.2f)
            limb(0f, 6f, 0f, -70f, 0f, -132f, 6.6f)
        }

    /** One ribbed column that may bend once on its way up. */
    private fun CutoutBuilder.limb(
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        radius: Float,
    ) {
        val spine: Path.() -> Unit = {
            moveTo(x0, y0)
            quadTo(x1, y1 + 2f, x2, y1 - (y1 - y2) * 0.35f)
            lineTo(x2, y2)
        }
        strip(radius * 2f, tone = 0f, light = 0.50f, lift = 0.5f, draw = spine)
        strip(radius * 0.9f, tone = 0f, light = 0.42f) {
            spine()
            offset(radius * 0.52f, 0f)
        }
        for (rib in -2..2) {
            strip(0.5f, tone = 0.45f, light = 0.52f) {
                spine()
                offset(rib * radius * 0.36f, 0f)
            }
        }
    }

    private fun Path.blade(
        random: SeededRandom,
        width: Float,
        height: Float,
        thickness: Float,
    ) {
        val x = random.range(-1f, 1f) * width * 0.6f
        val lean = x * 0.55f + random.range(-1f, 1f) * width * 0.35f
        val tip = -height * random.range(0.45f, 1f)
        moveTo(x - thickness, 5f)
        quadTo(x - thickness + lean * 0.15f, tip * 0.55f, x + lean, tip)
        quadTo(x + thickness + lean * 0.25f, tip * 0.5f, x + thickness, 5f)
        close()
    }

    /** A leaf cluster: a small polygon with a ragged edge. */
    private fun Path.clump(
        random: SeededRandom,
        x: Float,
        y: Float,
        radius: Float,
    ) {
        val points = if (radius < 3f) 6 else 13
        val start = random.nextFloat() * 6.28f
        for (i in 0 until points) {
            val angle = start + i * 2f * PI.toFloat() / points
            val r = radius * if (i % 2 == 0) random.range(0.88f, 1.15f) else random.range(0.60f, 0.84f)
            if (i == 0) moveTo(x + r * cos(angle), y + r * sin(angle)) else lineTo(x + r * cos(angle), y + r * sin(angle))
        }
        close()
    }
}

/** A straight limb that narrows from [startRadius] to [endRadius]. */
internal fun Path.taper(
    x0: Float,
    y0: Float,
    x1: Float,
    y1: Float,
    startRadius: Float,
    endRadius: Float,
) {
    val length = kotlin.math.hypot(x1 - x0, y1 - y0).coerceAtLeast(0.001f)
    val nx = -(y1 - y0) / length
    val ny = (x1 - x0) / length
    moveTo(x0 + nx * startRadius, y0 + ny * startRadius)
    lineTo(x1 + nx * endRadius, y1 + ny * endRadius)
    lineTo(x1 - nx * endRadius, y1 - ny * endRadius)
    lineTo(x0 - nx * startRadius, y0 - ny * startRadius)
    close()
}
