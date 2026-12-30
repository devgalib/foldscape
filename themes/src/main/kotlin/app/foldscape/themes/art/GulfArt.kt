package app.foldscape.themes.art

import android.graphics.Path
import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.art.Cutout
import app.foldscape.engine.paper.art.CutoutBuilder
import app.foldscape.engine.paper.art.blob
import app.foldscape.engine.paper.art.box
import app.foldscape.engine.paper.art.cutout
import app.foldscape.engine.paper.art.disc
import app.foldscape.engine.paper.art.halo
import app.foldscape.engine.paper.art.line
import app.foldscape.engine.paper.art.polygon
import app.foldscape.engine.paper.art.star
import kotlin.math.cos
import kotlin.math.sin

/**
 * A roof terrace above an old town on the Gulf.
 *
 * Coral stone and gypsum plaster, wind towers that catch the breeze for the rooms below, carved
 * screens and date palms: what towns from Kuwait to Dubai were built of before the 1950s.
 */
internal object GulfArt {
    /** Distance between two columns of the arcade. The arch and the parapet are cut to this measure. */
    private const val BAY = 420f
    private const val OPENING = 188f

    val all: List<Cutout> =
        listOf(
            arch(),
            column(),
            parapet(),
            windTower("gulf_tower", height = 104f, width = 34f),
            house("gulf_house_a", seed = 3, width = 118f, height = 62f),
            house("gulf_house_b", seed = 8, width = 88f, height = 82f),
            house("gulf_house_c", seed = 14, width = 150f, height = 50f),
            minaret(),
            dome(),
            lantern(),
            halo("gulf_lamplight", 230f),
            vine("gulf_vine_a", seed = 5, reach = 190f),
            vine("gulf_vine_b", seed = 12, reach = 120f),
            pot(),
            cutout("gulf_pane", Ink.GLASS, Ink.WOOD, lift = 0f) { print(tone = 0.1f, light = 0.46f) { window(0f, 0f) } },
        )

    /** The opening: a pointed arch whose edge is cut into shallow lobes. */
    private fun Path.lobed(
        half: Float,
        rise: Float,
        lobes: Int,
        depth: Float,
        foot: Float,
        open: Boolean = false,
    ) {
        fun edge(t: Float): Pair<Float, Float> {
            // A quarter ellipse, drawn up to a point near the crown.
            val a = t * 1.5708f
            val lift = 1f + 0.10f * t * t * t
            return half * cos(a) to -rise * sin(a) * lift
        }
        moveTo(-half, foot)
        lineTo(-half, 0f)
        for (side in 0..1) {
            for (i in 0 until lobes) {
                val from = if (side == 0) i / lobes.toFloat() else 1f - i / lobes.toFloat()
                val to = if (side == 0) (i + 1) / lobes.toFloat() else 1f - (i + 1) / lobes.toFloat()
                val (mx, my) = edge((from + to) / 2f)
                val (ex, ey) = edge(to)
                val sign = if (side == 0) -1f else 1f
                val stretch = 1f + depth / half
                quadTo(sign * mx * stretch, my * stretch - depth * 0.3f, sign * ex, ey)
            }
        }
        lineTo(half, foot)
        if (!open) close()
    }

    /** The head of one bay, from the capitals to beyond the upper edge of the screen. Stands on the capitals. */
    private fun arch() =
        cutout("gulf_arch", Ink.WALL, Ink.RANGE_SHADE, lift = 1.1f) {
            val half = BAY / 2f + 1f
            val top = -330f
            // The far edge of the opening, in its own shade, gives the wall its thickness.
            sheet(tone = 0.34f, light = 0.42f, crisp = false) {
                box(-half, top, half, 6f)
                op(Path().apply { lobed(OPENING - 9f, 206f, 7, 13f, 12f) }, Path.Op.DIFFERENCE)
            }
            sheet(light = 0.50f, foot = 0.47f, lift = 0.7f) {
                box(-half, top, half, 6f)
                op(Path().apply { lobed(OPENING, 216f, 7, 14f, 12f) }, Path.Op.DIFFERENCE)
            }
            // A raised band follows the opening, and a fine one runs beside it.
            for ((gap, width, light) in listOf(Triple(11f, 1.4f, 0.41f), Triple(14f, 3.2f, 0.56f), Triple(19f, 0.8f, 0.42f))) {
                strip(width, tone = 0.12f, light = light) {
                    lobed(OPENING + gap, 216f + gap, 7, 14f, foot = 0f, open = true)
                }
            }
            for (side in intArrayOf(-1, 1)) spandrel(side * 150f, -252f)
            // The frieze above.
            print(tone = 0.16f, light = 0.44f) { box(-half, -300f, half, -297.6f) }
            print(tone = 0.04f, light = 0.56f) { box(-half, -297.6f, half, -294f) }
        }

    /** Carved gypsum: an eight-pointed star in a ring of petals, in low relief. */
    private fun CutoutBuilder.spandrel(
        x: Float,
        y: Float,
    ) {
        strip(1.2f, tone = 0.16f, light = 0.42f) { addCircle(x, y, 27f, Path.Direction.CW) }
        strip(0.9f, tone = 0.02f, light = 0.58f) { addCircle(x, y + 1.3f, 27f, Path.Direction.CW) }
        for (i in 0 until 16) {
            val a = i * 0.3927f
            print(tone = 0.18f, light = 0.43f) {
                val cx = x + 20.5f * cos(a)
                val cy = y + 20.5f * sin(a)
                addOval(cx - 2.6f, cy - 2.6f, cx + 2.6f, cy + 2.6f, Path.Direction.CW)
            }
        }
        print(tone = 0.2f, light = 0.42f) { star(8, 15.5f, 11.4f, x, y) }
        print(tone = 0.02f, light = 0.55f) { star(8, 12.6f, 9.2f, x, y + 0.7f) }
        print(tone = 0.22f, light = 0.42f) { star(8, 6.4f, 3.4f, x, y) }
    }

    /** The pier between two bays, from the terrace up to the arch. Hangs from its capital. */
    private fun column() =
        cutout("gulf_column", Ink.WALL, Ink.RANGE_SHADE, lift = 1f) {
            val half = BAY / 2f - OPENING
            val foot = 560f
            sheet(tone = 0.34f, light = 0.42f, crisp = false) { box(-half - 9f, 0f, half + 9f, foot) }
            sheet(light = 0.52f, foot = 0.47f, lift = 0.7f) { box(-half + 1f, 0f, half - 1f, foot) }
            // Engaged shafts on both corners catch the light on one side.
            for (side in intArrayOf(-1, 1)) {
                val x = side * (half - 4.5f)
                print(tone = 0.05f, light = 0.56f, foot = 0.50f) { box(x - 3f, 24f, x, foot - 26f) }
                print(tone = 0.16f, light = 0.42f, foot = 0.40f) { box(x, 24f, x + 3f, foot - 26f) }
            }
            // A carved panel.
            print(tone = 0.16f, light = 0.43f) { box(-9f, 54f, 9f, foot - 60f, 9f) }
            print(tone = 0.03f, light = 0.53f) { box(-7.4f, 56f, 7.4f, foot - 62f, 7.4f) }
            var y = 72f
            while (y < foot - 76f) {
                print(tone = 0.18f, light = 0.43f) { star(4, 5.2f, 2.3f, 0f, y) }
                y += 17f
            }
            for ((top, wide, light) in listOf(Triple(-4f, 8f, 0.57f), Triple(4f, 5f, 0.50f), Triple(11f, 2.4f, 0.45f))) {
                sheet(light = light, foot = light - 0.05f, lift = 0.35f, crisp = false) { box(-half - wide, top, half + wide, top + 8f, 1.5f) }
            }
            sheet(light = 0.54f, foot = 0.46f, lift = 0.35f, crisp = false) { box(-half - 4f, foot - 22f, half + 4f, foot + 4f, 1.5f) }
        }

    /** One bay of the parapet: a coping, posts, and screens with a star pattern cut right through. */
    private fun parapet() =
        cutout("gulf_parapet", Ink.WALL, Ink.RANGE_SHADE, lift = 0.8f) {
            val half = BAY / 2f + 1f
            print(tone = 0.62f, light = 0.33f) { box(-half, -84f, half, 60f) }
            sheet(tone = 0.06f, light = 0.49f, foot = 0.44f, lift = 0.4f, crisp = false) {
                box(-half, -88f, half, 60f)
                val cut = Path()
                for (panel in 0 until 3) {
                    val centre = (panel - 1) * 140f
                    for (row in 0 until 4) {
                        for (column in -4..4) {
                            val x = centre + column * 13.4f
                            val y = -68f + row * 13.4f
                            cut.star(8, 5.3f, 3.5f, x, y)
                            if (column < 4 && row < 3) cut.polygon(x + 6.7f, y + 3.4f, x + 10f, y + 6.7f, x + 6.7f, y + 10f, x + 3.4f, y + 6.7f)
                        }
                    }
                }
                op(cut, Path.Op.DIFFERENCE)
            }
            for (panel in 0..3) {
                val x = -210f + panel * 140f
                sheet(light = 0.53f, foot = 0.46f, lift = 0.35f, crisp = false) { box(x - 9f, -90f, x + 9f, 60f) }
            }
            sheet(light = 0.57f, foot = 0.52f, lift = 0.5f) { box(-half, -99f, half, -87f) }
            print(tone = 0.14f, light = 0.44f) { box(-half, -87f, half, -85f) }
            sheet(light = 0.51f, foot = 0.45f, lift = 0.35f, crisp = false) { box(-half, -18f, half, 60f) }
        }

    private fun CutoutBuilder.crenels(
        left: Float,
        right: Float,
        top: Float,
    ) {
        var x = left + 3f
        while (x + 4f < right) {
            print(tone = 0.03f, light = 0.53f) { polygon(x, top, x, top - 2.6f, x + 2f, top - 4.4f, x + 4f, top - 2.6f, x + 4f, top) }
            x += 7f
        }
    }

    private fun windTower(
        id: String,
        height: Float,
        width: Float,
    ) = cutout(id, Ink.WALL, Ink.RANGE_SHADE, lift = 0.5f) {
        val half = width / 2f
        val head = -height + 44f
        sheet(light = 0.51f, foot = 0.45f, crisp = false) { box(-half, -height, half, 8f) }
        print(tone = 0.18f, light = 0.42f, foot = 0.40f) { box(half * 0.42f, -height, half, 8f) }
        // Tall slots on all four sides lead the wind down.
        for (i in 0 until 4) {
            val x = -half + 3.4f + i * (width - 6.8f) / 4f
            print(tone = 0.8f, light = 0.30f, foot = 0.36f) { box(x + 1f, -height + 7f, x + (width - 6.8f) / 4f - 1f, head - 4f, 2f) }
        }
        print(tone = 0.05f, light = 0.56f) { box(-half - 1.5f, -height - 1.5f, half + 1.5f, -height + 2f) }
        print(tone = 0.05f, light = 0.55f) { box(-half - 1f, head - 1f, half + 1f, head + 1.4f) }
        // Mangrove poles stick out and carry the plasterer's ladder.
        for (row in 0..1) {
            for (x in floatArrayOf(-half - 4f, half)) {
                print(tone = 0.9f, light = 0.40f) {
                    box(
                        x,
                        head + 6f + row * 16f,
                        x + 4f,
                        head + 7.2f + row * 16f,
                    )
                }
            }
        }
    }

    private fun house(
        id: String,
        seed: Int,
        width: Float,
        height: Float,
    ) = cutout(id, Ink.WALL, Ink.RANGE_SHADE, lift = 0.5f) {
        val random = SeededRandom(seed)
        val half = width / 2f
        sheet(light = 0.51f, foot = 0.45f, crisp = false) { box(-half, -height, half, 10f) }
        print(tone = 0.17f, light = 0.42f, foot = 0.41f) { box(half * 0.55f, -height, half, 10f) }
        crenels(-half, half, -height)
        print(tone = 0.12f, light = 0.45f) { box(-half, -height + 6f, half, -height + 7.2f) }
        val columns = (width / 17f).toInt()
        val pitch = width / columns
        for (row in 0 until (height / 26f).toInt()) {
            for (i in 0 until columns) {
                if (random.nextFloat() < 0.24f) continue
                val x = -half + (i + 0.5f) * pitch
                val y = -height + 14f + row * 25f
                val lit = random.nextFloat() < 0.36f
                if (lit) {
                    part("gulf_pane", x, y)
                } else {
                    print(tone = 0.72f, light = 0.34f) { window(x, y) }
                }
            }
        }
    }

    private fun Path.window(
        x: Float,
        y: Float,
    ) {
        moveTo(x - 2.8f, y + 12f)
        lineTo(x - 2.8f, y + 3f)
        quadTo(x - 2.4f, y + 0.6f, x, y - 0.8f)
        quadTo(x + 2.4f, y + 0.6f, x + 2.8f, y + 3f)
        lineTo(x + 2.8f, y + 12f)
        close()
    }

    private fun minaret() =
        cutout("gulf_minaret", Ink.WALL, Ink.RANGE_SHADE, lift = 0.5f) {
            sheet(light = 0.53f, foot = 0.47f, crisp = false) { polygon(-8f, 8f, -6f, -118f, 6f, -118f, 8f, 8f) }
            print(tone = 0.17f, light = 0.43f) { polygon(2.6f, 8f, 2f, -118f, 6f, -118f, 8f, 8f) }
            for (y in floatArrayOf(-34f, -70f, -104f)) strip(0.9f, tone = 0.2f, light = 0.44f) { line(-7.4f, y, 7.4f, y) }
            sheet(light = 0.56f, foot = 0.46f, lift = 0.3f, crisp = false) { polygon(-10f, -122f, 10f, -122f, 6.4f, -114f, -6.4f, -114f) }
            for (i in -1..1) print(tone = 0.04f, light = 0.54f) { box(i * 4.2f - 0.9f, -136f, i * 4.2f + 0.9f, -121f) }
            sheet(light = 0.55f, foot = 0.47f, lift = 0.25f, crisp = false) {
                moveTo(-6.4f, -135f)
                cubicTo(-7.6f, -146f, -3f, -151f, 0f, -157f)
                cubicTo(3f, -151f, 7.6f, -146f, 6.4f, -135f)
                close()
            }
            part("taj_finial", 0f, -156f, scale = 0.42f)
        }

    private fun dome() =
        cutout("gulf_dome", Ink.WALL, Ink.RANGE_SHADE, lift = 0.5f) {
            sheet(light = 0.51f, foot = 0.45f, crisp = false) { box(-46f, -34f, 46f, 8f) }
            crenels(-46f, 46f, -34f)
            print(tone = 0.05f, light = 0.50f) { box(-25f, -44f, 25f, -34f) }
            for (i in -3..3) print(tone = 0.7f, light = 0.35f) { box(i * 6.6f - 1.4f, -42f, i * 6.6f + 1.4f, -35f, 1.4f) }
            sheet(light = 0.56f, foot = 0.49f, lift = 0.3f, crisp = false) {
                moveTo(-26f, -44f)
                cubicTo(-28f, -70f, -9f, -76f, 0f, -82f)
                cubicTo(9f, -76f, 28f, -70f, 26f, -44f)
                close()
            }
            print(tone = 0.15f, light = 0.45f) {
                moveTo(10f, -44f)
                cubicTo(15f, -64f, 6f, -74f, 0f, -82f)
                cubicTo(9f, -76f, 28f, -70f, 26f, -44f)
                close()
            }
            part("taj_finial", 0f, -81f, scale = 0.6f)
            for (x in floatArrayOf(-30f, -14f, 14f, 30f)) print(tone = 0.72f, light = 0.34f) { window(x, -22f) }
        }

    /** Stands on the parapet, and lights up the stone around it after dark. */
    private fun lantern() =
        cutout("gulf_lantern", Ink.DARK, Ink.ACCENT_2, lift = 0.4f) {
            part("gulf_lamplight", 0f, -30f)
            part("festoon_fanous", 0f, -71f, scale = 0.86f)
            sheet(tone = 0.5f, light = 0.46f, foot = 0.38f, lift = 0.4f, crisp = false) { polygon(-6f, -12f, 6f, -12f, 9f, 0.5f, -9f, 0.5f) }
        }

    /** Bougainvillea that has grown along the arch and hangs down from it. */
    private fun vine(
        id: String,
        seed: Int,
        reach: Float,
    ) = cutout(id, Ink.PINE, Ink.LEAF_3, lift = 0.6f) {
        val random = SeededRandom(seed)
        val stems =
            List(7) {
                val x = random.range(-26f, 26f)
                floatArrayOf(x, random.range(-14f, 4f), x + random.range(-16f, 16f), reach * random.range(0.35f, 1f))
            }
        for ((x0, y0, x1, y1) in stems.map { Quad(it[0], it[1], it[2], it[3]) }) {
            strip(0.8f, tone = 0.1f, light = 0.40f) {
                moveTo(x0, y0)
                quadTo(x0 + (x1 - x0) * 1.3f, (y0 + y1) / 2f, x1, y1)
            }
        }
        for (pass in 0..2) {
            sheet(tone = if (pass == 1) 0.12f else 0.02f, light = 0.40f + pass * 0.06f, lift = if (pass == 0) 0.7f else 0.35f, crisp = false) {
                for (stem in stems) {
                    val count = (stem[3] / 5f).toInt()
                    repeat(count) {
                        val t = random.nextFloat().let { t -> t * (0.55f + 0.45f * t) }
                        val u = 1f - t
                        val bend = stem[0] + (stem[2] - stem[0]) * 1.3f
                        val x = u * u * stem[0] + 2 * u * t * bend + t * t * stem[2] + random.range(-8f, 8f) * (1.2f - t)
                        val y = stem[1] + (stem[3] - stem[1]) * t + random.range(-4f, 4f)
                        leaf(x, y, random.range(2.6f, 4.6f), random.range(0f, 6.28f))
                    }
                }
            }
        }
        // Papery bracts in small bunches, more of them towards the tips.
        for (pass in 0..1) {
            print(tone = if (pass == 0) 0.86f else 1f, light = if (pass == 0) 0.43f else 0.53f) {
                for (stem in stems) {
                    repeat(6) {
                        val t = random.range(0.15f, 1f)
                        val u = 1f - t
                        val bend = stem[0] + (stem[2] - stem[0]) * 1.3f
                        val cx = u * u * stem[0] + 2 * u * t * bend + t * t * stem[2] + random.range(-5f, 5f)
                        val cy = stem[1] + (stem[3] - stem[1]) * t
                        repeat(4) { leaf(cx + random.range(-4f, 4f), cy + random.range(-4f, 4f), random.range(1.8f, 3f), random.range(0f, 6.28f)) }
                    }
                }
            }
        }
    }

    private data class Quad(
        val a: Float,
        val b: Float,
        val c: Float,
        val d: Float,
    )

    private fun Path.leaf(
        x: Float,
        y: Float,
        size: Float,
        angle: Float,
    ) {
        val c = cos(angle) * size
        val s = sin(angle) * size
        moveTo(x - c, y - s)
        quadTo(x + s * 0.7f, y - c * 0.7f, x + c, y + s)
        quadTo(x - s * 0.7f, y + c * 0.7f, x - c, y - s)
        close()
    }

    /** A clay pot with a clipped myrtle on the parapet. */
    private fun pot() =
        cutout("gulf_pot", Ink.ROOF, Ink.LEAF_1, lift = 0.4f) {
            val random = SeededRandom(21)
            for (pass in 0..2) {
                sheet(tone = 1f, light = 0.38f + pass * 0.07f, lift = if (pass == 0) 0.6f else 0.3f, crisp = false) {
                    repeat(90) {
                        val a = random.range(0f, 6.28f)
                        val r = 19f * kotlin.math.sqrt(random.nextFloat())
                        leaf(r * cos(a) - pass * 1.6f, -43f + r * sin(a) * 1.05f - pass * 2f, random.range(2f, 3.6f), random.range(0f, 6.28f))
                    }
                }
            }
            sheet(light = 0.52f, foot = 0.44f, crisp = false) { blob(-13f, -22f, 0f, -23f, 13f, -22f, 14f, -12f, 9f, 0f, 0f, 1f, -9f, 0f, -14f, -12f) }
            print(tone = 0f, light = 0.43f) { polygon(6f, -22f, 13f, -22f, 13.6f, -12f, 9f, 0f, 4f, 0f) }
            sheet(light = 0.56f, foot = 0.50f, lift = 0.3f, crisp = false) { box(-15f, -26f, 15f, -21f, 1.6f) }
            print(tone = 0f, light = 0.47f) { disc(-5f, -12f, 1.2f) }
        }
}
