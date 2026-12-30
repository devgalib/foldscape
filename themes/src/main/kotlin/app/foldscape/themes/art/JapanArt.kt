package app.foldscape.themes.art

import android.graphics.Path
import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.core.lerp
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.art.Cutout
import app.foldscape.engine.paper.art.CutoutBuilder
import app.foldscape.engine.paper.art.Motion
import app.foldscape.engine.paper.art.blob
import app.foldscape.engine.paper.art.box
import app.foldscape.engine.paper.art.cutout
import app.foldscape.engine.paper.art.disc
import app.foldscape.engine.paper.art.line
import app.foldscape.engine.paper.art.polygon
import kotlin.math.abs
import kotlin.math.pow

/**
 * Chureito Pagoda above Fujiyoshida, with Mount Fuji behind it.
 *
 * Five storeys of white plaster between vermilion posts, grey tiled roofs with lifted corners,
 * and a bronze finial about a quarter of the total height.
 */
internal object JapanArt {
    val all: List<Cutout> =
        listOf(
            fuji(),
            pagoda(),
            roof(),
            finial(),
            torii(),
            lantern(),
            machiya("machiya_a", half = 26f, seed = 3),
            machiya("machiya_b", half = 19f, seed = 8),
            tiles("machiya_a-roof", half = 26f),
            tiles("machiya_b-roof", half = 19f),
            pine("matsu_a", seed = 5, height = 120f),
            pine("matsu_b", seed = 16, height = 92f),
            railcar("fuji_cab", cab = true),
            railcar("fuji_coach", cab = false),
        )

    /** Fuji's profile: a small broken crater rim and flanks that flatten towards the plain. */
    private fun flank(x: Float): Float {
        val t = ((abs(x) - CRATER) / (REACH - CRATER)).coerceIn(0f, 1f)
        return -SUMMIT * (1f - t).pow(1.62f)
    }

    private fun fuji() =
        cutout("fuji", Ink.RANGE, Ink.SNOWCAP, lift = 0.9f) {
            val random = SeededRandom(12)
            val outline =
                List(81) { i ->
                    val x = lerp(-REACH, REACH, i / 80f)
                    val rim = if (abs(x) < CRATER) 4f + 3.6f * kotlin.math.sin(x * 0.33f + 1f) + random.range(-2.4f, 2.6f) else random.range(-0.9f, 0.9f)
                    x to flank(x) + rim
                }

            fun Path.slope(from: Int) {
                moveTo(outline[from].first, 30f)
                for (i in from..80) lineTo(outline[i].first, outline[i].second)
                lineTo(REACH, 30f)
                close()
            }
            sheet(light = 0.53f, foot = 0.50f, crisp = false) { slope(0) }
            // The eastern flank turns from the sun along a line that wanders down the mountain.
            print(tone = 0f, light = 0.44f, foot = 0.48f) {
                moveTo(6f, -SUMMIT + 3f)
                for (i in 42..80) lineTo(outline[i].first, outline[i].second)
                lineTo(REACH, 30f)
                lineTo(110f, 30f)
                for (i in 6 downTo 1) lineTo(6f + i * 15f + random.range(-9f, 9f), -SUMMIT + i * SUMMIT / 7f)
                close()
            }
            // Erosion gullies run straight down from the rim.
            repeat(34) {
                val top = random.range(-1f, 1f)
                val from = random.range(0.18f, 0.55f)
                val to = from + random.range(0.15f, 0.36f)
                gully(top, from, to, random.range(1.2f, 3.4f), tone = 0f, light = if (top > 0.05f) 0.40f else 0.47f)
            }
            snow(random)
            repeat(26) {
                val top = random.range(-0.95f, 0.95f)
                val from = random.range(0.03f, 0.2f)
                gully(top, from, from + random.range(0.08f, 0.2f), random.range(0.8f, 2f), tone = 0.55f, light = 0.45f)
            }
        }

    /** The snow cap, with long tongues in the gullies. The shaded side is printed bluer. */
    private fun CutoutBuilder.snow(random: SeededRandom) {
        val tongues = List(27) { if (it % 2 == 0) random.range(0.33f, 0.56f) else random.range(0.20f, 0.30f) }

        fun Path.cap(
            first: Int,
            last: Int,
        ) {
            val start = lerp(-1f, 1f, first / 26f)
            val end = lerp(-1f, 1f, last / 26f)
            moveTo(at(start, 0f).first, at(start, 0f).second)
            for (i in first..last) {
                val side = lerp(-1f, 1f, i / 26f)
                val (x, y) = at(side, tongues[i])
                lineTo(x, y)
            }
            for (i in 12 downTo 0) {
                val (x, y) = at(end, tongues[last] * i / 12f)
                lineTo(x, y)
            }
            close()
        }
        print(tone = 0.97f, light = 0.53f, foot = 0.50f) { cap(0, 26) }
        print(tone = 0.78f, light = 0.45f, foot = 0.47f) { cap(14, 26) }
    }

    /** A point on the mountain: [side] is -1..1 across, [down] 0 at the rim and 1 at the foot. */
    private fun at(
        side: Float,
        down: Float,
    ): Pair<Float, Float> {
        val y = -SUMMIT * (1f - down)
        // Invert the profile for the half width at this height.
        val half = CRATER + (REACH - CRATER) * (1f - (1f - down).coerceIn(0f, 1f).pow(1f / 1.62f))
        return side * half to y
    }

    private fun CutoutBuilder.gully(
        side: Float,
        from: Float,
        to: Float,
        width: Float,
        tone: Float,
        light: Float,
    ) = print(tone, light, foot = 0.49f) {
        val (x0, y0) = at(side, from)
        val (x1, y1) = at(side, (from + to) / 2f)
        val (x2, y2) = at(side * 1.02f, to)
        polygon(x0, y0, x1 + width, y1, x2, y2, x1 - width * 0.6f, y1)
    }

    private fun pagoda() =
        cutout("pagoda", Ink.WALL, Ink.ACCENT_1, lift = 0.6f) {
            sheet(tone = 0f, light = 0.38f, foot = 0.34f, crisp = false) { polygon(-46f, 8f, -43f, -9f, 43f, -9f, 46f, 8f) }
            print(tone = 0f, light = 0.46f) { box(-44f, -11.4f, 44f, -8.6f) }
            var floor = -10f
            for (storey in 0 until 5) {
                val half = 31f - storey * 3f
                val height = STOREY - storey * 1.6f
                val head = floor - height + 12f
                sheet(light = 0.52f, foot = 0.47f, crisp = false) { box(-half, head - 10f, half, floor) }
                print(tone = 0f, light = 0.42f) { box(half * 0.52f, head - 10f, half, floor) }
                // Posts and tie beams.
                for (post in floatArrayOf(-1f, -0.36f, 0.36f, 1f)) {
                    print(
                        tone = 1f,
                        light =
                            if (post >
                                0.5f
                            ) {
                                0.42f
                            } else {
                                0.52f
                            },
                    ) { box(post * (half - 1.4f) - 1.5f, head - 10f, post * (half - 1.4f) + 1.5f, floor) }
                }
                print(tone = 1f, light = 0.50f) {
                    box(-half, head - 1f, half, head + 1.6f)
                    box(-half, floor - 2.4f, half, floor)
                }
                // Doors in the middle bay, slatted windows beside them.
                print(tone = 1f, light = 0.36f) { box(-half * 0.28f, head + 3f, half * 0.28f, floor - 2.4f) }
                for (side in intArrayOf(-1, 1)) {
                    for (bar in 0 until 5) {
                        print(tone = 1f, light = 0.40f) {
                            box(
                                side * half * 0.67f + (bar - 2) * 1.9f - 0.45f,
                                head + 4f,
                                side * half * 0.67f + (bar - 2) * 1.9f + 0.45f,
                                floor - 5f,
                            )
                        }
                    }
                }
                // Brackets under the eaves.
                print(tone = 1f, light = 0.42f, foot = 0.36f) { polygon(-half - 9f, head - 12f, half + 9f, head - 12f, half, head - 3f, -half, head - 3f) }
                // Balcony of the storey.
                if (storey > 0) {
                    strip(0.9f, tone = 1f, light = 0.53f) {
                        line(-half - 6f, floor - 7f, half + 6f, floor - 7f)
                        line(-half - 6f, floor - 3.8f, half + 6f, floor - 3.8f)
                        for (i in 0..10) line(-half - 6f + i * (half + 6f) / 5f, floor - 7f, -half - 6f + i * (half + 6f) / 5f, floor)
                    }
                }
                part("pagoda_roof", 0f, head - 11f, scale = 1f - storey * 0.075f)
                if (storey == 1) part("glow_large", 0f, floor - 12f)
                floor -= height
            }
            part("pagoda_finial", 0f, floor - 4f)
        }

    /** One tiled roof. Corners lift, and the ribs of the tiles fan towards the eaves. */
    private fun roof() =
        cutout("pagoda_roof", Ink.ROOF, Ink.ACCENT_1, lift = 0.5f) {
            print(tone = 1f, light = 0.44f) {
                moveTo(-56f, -2f)
                quadTo(-34f, 4.6f, 0f, 4.6f)
                quadTo(34f, 4.6f, 56f, -2f)
                lineTo(52f, 1f)
                quadTo(32f, 7f, 0f, 7f)
                quadTo(-32f, 7f, -52f, 1f)
                close()
            }
            sheet(light = 0.55f, foot = 0.44f) { eaves() }
            for (i in -12..12) {
                strip(0.45f, tone = 0f, light = 0.40f) {
                    moveTo(i * 2.1f, -16f)
                    quadTo(i * 3f, -5f, i * 4.4f, 3.4f - (i / 12f) * (i / 12f) * 6f)
                }
            }
            print(tone = 0f, light = 0.40f) {
                moveTo(20f, -17f)
                quadTo(34f, -8f, 60f, -7f)
                quadTo(48f, -2f, 38f, 1.4f)
                close()
            }
            strip(1.5f, tone = 0f, light = 0.58f) {
                moveTo(-27f, -17f)
                quadTo(-40f, -8f, -60f, -6.6f)
                moveTo(27f, -17f)
                quadTo(40f, -8f, 60f, -6.6f)
            }
        }

    private fun Path.eaves() {
        moveTo(-28f, -18f)
        lineTo(28f, -18f)
        quadTo(38f, -8.6f, 61f, -8f)
        quadTo(42f, 4.4f, 0f, 4.8f)
        quadTo(-42f, 4.4f, -61f, -8f)
        quadTo(-38f, -8.6f, -28f, -18f)
        close()
    }

    /** The sorin: a mast with nine rings and a flame. */
    private fun finial() =
        cutout("pagoda_finial", Ink.ACCENT_2, Ink.DARK, lift = 0.25f) {
            print(tone = 0.4f, light = 0.42f) { box(-5f, -10f, 5f, -2f, 1f) }
            strip(1.5f, tone = 0.35f, light = 0.46f) { line(0f, -4f, 0f, -72f) }
            for (i in 0 until 9) {
                val half = 5.4f - i * 0.36f
                print(tone = 0.25f, light = 0.50f) { box(-half, -16f - i * 4.6f, half, -14f - i * 4.6f, 1f) }
            }
            print(tone = 0.2f, light = 0.54f) { blob(0f, -72f, 3f, -64f, 1f, -58f, -1f, -58f, -3f, -64f) }
        }

    private fun torii() =
        cutout("torii", Ink.ACCENT_1, Ink.DARK, lift = 0.5f) {
            for (side in intArrayOf(-1, 1)) {
                sheet(light = 0.52f, foot = 0.46f, crisp = false) {
                    polygon(
                        side * 34f - 3.4f,
                        8f,
                        side * 30f - 2.8f,
                        -66f,
                        side * 30f + 2.8f,
                        -66f,
                        side * 34f + 3.4f,
                        8f,
                    )
                }
                print(tone = 0f, light = 0.42f) { polygon(side * 34f + 1f, 8f, side * 30f + 0.8f, -66f, side * 30f + 2.8f, -66f, side * 34f + 3.4f, 8f) }
                print(tone = 0.9f, light = 0.45f) { box(side * 34f - 4.4f, -4f, side * 34f + 4.4f, 8f) }
            }
            sheet(light = 0.50f, lift = 0.4f) { box(-40f, -55f, 40f, -50f) }
            print(tone = 0f, light = 0.45f) { box(-2.6f, -66f, 2.6f, -55f) }
            sheet(light = 0.52f, foot = 0.46f, lift = 0.4f) {
                moveTo(-49f, -77f)
                quadTo(0f, -68f, 49f, -77f)
                lineTo(46f, -69f)
                quadTo(0f, -61f, -46f, -69f)
                close()
            }
            print(tone = 0.95f, light = 0.50f) {
                moveTo(-50f, -79.6f)
                quadTo(0f, -70f, 50f, -79.6f)
                lineTo(49f, -75.6f)
                quadTo(0f, -66.6f, -49f, -75.6f)
                close()
            }
        }

    private fun lantern() =
        cutout("stone_lantern", Ink.RANGE_SHADE, Ink.WALL, lift = 0.35f) {
            sheet(tone = 0.4f, light = 0.46f, foot = 0.40f, crisp = false) { polygon(-9f, 6f, -7f, -3f, 7f, -3f, 9f, 6f) }
            sheet(tone = 0.4f, light = 0.50f, foot = 0.44f, lift = 0.2f, crisp = false) { polygon(-3.4f, -3f, -2.8f, -23f, 2.8f, -23f, 3.4f, -3f) }
            sheet(tone = 0.45f, light = 0.48f, lift = 0.2f, crisp = false) { polygon(-8f, -26f, 8f, -26f, 5f, -22f, -5f, -22f) }
            print(tone = 0.35f, light = 0.42f) { box(-5.4f, -36f, 5.4f, -26f) }
            part("lamp_glass", 0f, -31f, scale = 0.8f)
            sheet(tone = 0.45f, light = 0.52f, foot = 0.42f, lift = 0.4f, crisp = false) {
                moveTo(-13f, -37f)
                quadTo(-5f, -39f, -2f, -46f)
                lineTo(2f, -46f)
                quadTo(5f, -39f, 13f, -37f)
                quadTo(0f, -34f, -13f, -37f)
                close()
            }
            print(tone = 0.4f, light = 0.50f) { disc(0f, -47.6f, 2.2f) }
        }

    /** A town house of plaster and dark timber, broad side to the street. */
    private fun machiya(
        id: String,
        half: Float,
        seed: Int,
    ) = cutout(id, Ink.WALL, Ink.TRUNK, lift = 0.45f) {
        val random = SeededRandom(seed)
        sheet(light = 0.49f, foot = 0.44f, crisp = false) { box(-half, -34f, half, 6f) }
        print(tone = 0f, light = 0.40f) { box(half * 0.62f, -34f, half, 6f) }
        print(tone = 0.8f, light = 0.45f) {
            box(-half, -17.6f, half, -16f)
            var x = -half
            while (x <= half) {
                box(x - 0.5f, -34f, x + 0.9f, 6f)
                x += half / 2.5f
            }
        }
        for (i in 0 until 4) {
            val x = -half * 0.8f + i * half * 0.4f
            if (random.nextFloat() < 0.75f) part("cab_window", x, -26f, scale = 0.82f)
            print(tone = 0.55f, light = 0.42f) { box(x - 3.6f, -13f, x + 3.6f, 5f) }
        }
        part("$id-roof", 0f, -33f)
    }

    private fun tiles(
        id: String,
        half: Float,
    ) = cutout(id, Ink.ROOF, Ink.DARK, lift = 0.4f) {
        sheet(light = 0.53f, foot = 0.44f) {
            moveTo(-half * 0.74f, -15f)
            lineTo(half * 0.74f, -15f)
            quadTo(half * 0.95f, -5f, half + 7f, 0f)
            lineTo(half + 7f, 2.4f)
            lineTo(-half - 7f, 2.4f)
            lineTo(-half - 7f, 0f)
            quadTo(-half * 0.95f, -5f, -half * 0.74f, -15f)
            close()
        }
        val ribs = (half / 2f).toInt()
        for (i in -ribs..ribs) strip(0.4f, tone = 0f, light = 0.40f) { line(i * 1.46f, -14.4f, i * 2.1f, 2f) }
        print(tone = 0.3f, light = 0.40f) { box(-half * 0.78f, -17f, half * 0.78f, -14.4f, 1f) }
    }

    /** A garden pine: a leaning trunk that carries flat pads of needles. */
    private fun pine(
        id: String,
        seed: Int,
        height: Float,
    ) = cutout(id, Ink.PINE, Ink.TRUNK, lift = 0.55f) {
        val random = SeededRandom(seed)
        val lean = random.range(8f, 20f)
        strip(4.4f, tone = 1f, light = 0.46f) {
            moveTo(0f, 6f)
            cubicTo(-6f, -height * 0.3f, lean, -height * 0.45f, lean * 0.6f, -height * 0.86f)
        }
        val pads = 6
        for (i in 0 until pads) {
            val t = i / (pads - 1f)
            val side = if (i % 2 == 0) -1f else 1f
            val y = -height * lerp(0.42f, 0.97f, t)
            val x = lean * 0.5f + side * height * lerp(0.22f, 0.02f, t)
            val reach = height * lerp(0.27f, 0.15f, t)
            strip(1.6f, tone = 1f, light = 0.42f) { line(lean * 0.5f, y + height * 0.08f, x, y + 2f) }
            for (tier in 0..1) {
                sheet(light = 0.43f + tier * 0.09f, foot = 0.38f + tier * 0.06f, lift = 0.35f, crisp = false) {
                    repeat(24) {
                        val across = random.range(-1f, 1f)
                        val r = reach * random.range(0.12f, 0.24f)
                        needle(random, x + across * reach * (1f - tier * 0.2f), y - tier * reach * 0.12f - (1f - across * across) * reach * 0.20f, r)
                    }
                }
            }
        }
    }

    /** A tuft with a spiky upper edge. */
    private fun Path.needle(
        random: SeededRandom,
        x: Float,
        y: Float,
        r: Float,
    ) {
        moveTo(x - r, y + r * 0.35f)
        for (i in 0..8) {
            val angle = Math.PI * (1.0 - i / 8.0)
            val reach = r * if (i % 2 == 0) random.range(0.9f, 1.25f) else 0.7f
            lineTo(x + kotlin.math.cos(angle).toFloat() * reach, y - kotlin.math.sin(angle).toFloat() * reach * 0.7f)
        }
        lineTo(x + r, y + r * 0.35f)
        close()
    }

    /** The local line below the shrine: white cars with a blue band. */
    private fun railcar(
        id: String,
        cab: Boolean,
    ) = cutout(id, Ink.CLOUD, Ink.ACCENT_3, lift = 0.4f) {
        print(tone = 1f, light = 0.14f) { box(-50f, -10f, 50f, -5f) }
        sheet(light = 0.51f, foot = 0.45f) {
            if (cab) polygon(-55f, -8f, -55f, -40f, 46f, -40f, 53f, -30f, 55f, -20f, 55f, -8f) else box(-55f, -40f, 55f, -8f, 1.5f)
        }
        print(tone = 1f, light = 0.50f) { box(-55f, -17f, 55f, -11.6f) }
        print(tone = 1f, light = 0.62f) { box(-55f, -18.4f, 55f, -17.4f) }
        sheet(tone = 0.7f, light = 0.34f, lift = 0.2f, crisp = false) { polygon(-56f, -39f, -53f, -42f, 44f, -42f, 48f, -39f) }
        for (i in 0 until if (cab) 7 else 8) part("coach_window", -46f + i * 13f, -28f, scale = 1.2f)
        if (cab) part("headlight", 54f, -14f, behind = true)
        for (x in floatArrayOf(-40f, -28f, 28f, 40f)) part("bogie", x, -5f, Motion.SPIN, scale = 0.7f)
    }

    private const val SUMMIT = 262f
    private const val REACH = 440f
    private const val CRATER = 19f
    private const val STOREY = 41f
}
