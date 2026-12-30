package app.foldscape.themes.art

import android.graphics.Path
import app.foldscape.engine.core.SeededRandom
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

/**
 * The Taj Mahal seen across the Yamuna.
 *
 * Drawn to scale at [M] units to the metre from the usual published figures: a mausoleum 57 m wide
 * and 73 m high to the tip of its finial, on a plinth of 95 m and 6 m with a 42 m minaret at each corner, all
 * on a red sandstone river terrace. The mosque and its mirror image stand at either side.
 */
internal object MughalArt {
    /** Units per metre. */
    private const val M = 3.3f

    val all: List<Cutout> =
        listOf(
            taj(),
            tajDome(),
            chhatri(),
            minaret(),
            reflection(),
            mosque(),
            mosqueDome(),
            terrace(),
            palm("palm_a", seed = 4, height = 128f),
            palm("palm_b", seed = 15, height = 98f),
            cypress(),
            riverBoat(),
        ) + sari()

    /** A pointed Mughal arch. */
    private fun Path.iwan(
        x: Float,
        half: Float,
        top: Float,
        bottom: Float,
    ) {
        val spring = top + half * 1.05f
        moveTo(x - half, bottom)
        lineTo(x - half, spring)
        cubicTo(x - half, spring - half * 0.62f, x - half * 0.38f, top + half * 0.22f, x, top)
        cubicTo(x + half * 0.38f, top + half * 0.22f, x + half, spring - half * 0.62f, x + half, spring)
        lineTo(x + half, bottom)
        close()
    }

    /** An onion dome: it swells beyond its drum before closing to a point. */
    private fun Path.onion(
        half: Float,
        base: Float,
        height: Float,
        from: Float = -1f,
        to: Float = 1f,
    ) {
        moveTo(from * half * 0.90f, base)
        cubicTo(from * half * 1.12f, base - height * 0.20f, from * half * 1.12f, base - height * 0.52f, from * half * 0.52f, base - height * 0.80f)
        quadTo(from * half * 0.16f, base - height * 0.94f, 0f, base - height)
        quadTo(to * half * 0.16f, base - height * 0.94f, to * half * 0.52f, base - height * 0.80f)
        cubicTo(to * half * 1.12f, base - height * 0.52f, to * half * 1.12f, base - height * 0.20f, to * half * 0.90f, base)
        close()
    }

    private fun CutoutBuilder.recess(
        x: Float,
        half: Float,
        top: Float,
        bottom: Float,
    ) {
        print(tone = 0.24f, light = 0.45f) { iwan(x, half, top, bottom) }
        print(tone = 0.42f, light = 0.40f, foot = 0.44f) { iwan(x + half * 0.10f, half * 0.76f, top + half * 0.34f, bottom) }
        print(tone = 0.75f, light = 0.36f) { iwan(x + half * 0.10f, half * 0.36f, bottom - (bottom - top) * 0.44f, bottom) }
    }

    private fun taj() =
        cutout("taj", Ink.WALL, Ink.RANGE_SHADE, lift = 0.6f) {
            val base = -6f * M
            val wall = base - 21f * M
            val half = 28.5f * M
            val front = 20f * M
            part("taj_dome", 0f, wall)
            // Body: the lit front, with the chamfered corners falling into light shade on either side.
            sheet(light = 0.52f, foot = 0.49f, crisp = false) { box(-half, wall, half, base) }
            print(tone = 0.10f, light = 0.49f, foot = 0.47f) { box(-half, wall, -front, base) }
            print(tone = 0.18f, light = 0.43f, foot = 0.42f) { box(front, wall, half, base) }
            for (side in intArrayOf(-1, 1)) {
                val near = side * 15.6f * M
                val far = side * 24.3f * M
                for ((x, arch) in listOf(near to 3.2f * M, far to 2.5f * M)) {
                    recess(x, arch, wall + 2.2f * M, wall + 9.6f * M)
                    recess(x, arch, wall + 11.6f * M, base)
                    strip(0.35f, tone = 0.5f, light = 0.46f) { box(x - arch - 2f, wall + 1.3f * M, x + arch + 2f, base) }
                }
                strip(1.1f, tone = 0.06f, light = 0.56f) { line(side * half, base, side * half, wall - 4.4f * M) }
                print(tone = 0.05f, light = 0.55f) { disc(side * half, wall - 4.8f * M, 1.7f) }
            }
            strip(0.8f, tone = 0.3f, light = 0.44f) { line(-half, wall + 0.7f * M, half, wall + 0.7f * M) }
            // The great pishtaq rises above the parapet.
            val gate = 10.4f * M
            val crown = wall - 5.6f * M
            sheet(light = 0.55f, foot = 0.51f, lift = 0.4f, crisp = false) { box(-gate, crown, gate, base) }
            strip(0.9f, tone = 0.55f, light = 0.44f) { box(-gate + 3f, crown + 3f, gate - 3f, base) }
            strip(0.4f, tone = 0.6f, light = 0.44f) { box(-gate + 5f, crown + 5f, gate - 5f, base) }
            recess(0f, 7.2f * M, crown + 3.4f * M, base)
            // Inlaid scrolls in the spandrels.
            for (side in intArrayOf(-1, 1)) {
                print(tone = 0.45f, light = 0.46f) {
                    blob(
                        side * 5.4f * M,
                        crown + 4.2f * M,
                        side * 7.4f * M,
                        crown + 3.4f * M,
                        side * 7.5f * M,
                        crown + 6.4f * M,
                        side * 6.6f * M,
                        crown + 5.6f * M,
                    )
                }
                strip(1.2f, tone = 0.06f, light = 0.56f) { line(side * gate, base, side * gate, crown - 3.4f * M) }
                print(tone = 0.05f, light = 0.55f) { disc(side * gate, crown - 3.8f * M, 1.7f) }
            }
            for (i in -5..5) print(tone = 0.08f, light = 0.54f) { polygon(i * 6f - 2f, crown, i * 6f, crown - 3.2f, i * 6f + 2f, crown) }
            // Plinth with a blind arcade.
            val edge = 47.7f * M
            sheet(light = 0.53f, foot = 0.48f, lift = 0.4f, crisp = false) { box(-edge, base, edge, 10f) }
            print(tone = 0.06f, light = 0.58f) { box(-edge, base, edge, base + 1.4f) }
            for (i in -14..14) print(tone = 0.18f, light = 0.45f) { iwan(i * 10.6f, 3.6f, base + 4.4f, 0f) }
            for (side in intArrayOf(-1, 1)) part("taj_minaret", side * 45.2f * M, base, behind = true)
            // The far pair of minarets, nearer to the axis in perspective.
            for (side in intArrayOf(-1, 1)) part("taj_minaret", side * 35.4f * M, base, behind = true, scale = 0.86f)
        }

    private fun tajDome() =
        cutout("taj_dome", Ink.WALL, Ink.RANGE_SHADE, lift = 0.4f) {
            val half = 10.4f * M
            val drum = -7f * M
            for (side in intArrayOf(-1, 1)) part("taj_chhatri", side * 15.4f * M, 0f)
            sheet(light = 0.52f, foot = 0.48f, crisp = false) { box(-half * 0.90f, drum, half * 0.90f, 4f) }
            print(tone = 0.16f, light = 0.44f) { box(half * 0.46f, drum, half * 0.90f, 4f) }
            sheet(light = 0.55f, foot = 0.50f, lift = 0.35f, crisp = false) { onion(half, drum, 24.5f * M) }
            // Nested slices carry the shade around the curve.
            for ((k, l) in listOf(0.35f to 0.505f, 0.58f to 0.475f, 0.78f to 0.445f)) {
                print(tone = 0.12f, light = l, foot = l - 0.02f) {
                    onion(half, drum, 24.5f * M)
                    op(Path().apply { onion(half, drum, 24.5f * M, to = k) }, Path.Op.DIFFERENCE)
                    op(Path().apply { box(0f, drum - 24f * M, half * 1.4f, drum) }, Path.Op.INTERSECT)
                }
            }
            print(tone = 0.4f, light = 0.46f) { box(-half * 0.93f, drum - 1.2f, half * 0.93f, drum + 1.6f) }
            // Lotus at the crown under the gilded finial.
            print(tone = 0.28f, light = 0.46f) {
                polygon(
                    -5.4f,
                    drum - 23f * M,
                    0f,
                    drum - 24.9f * M,
                    5.4f,
                    drum - 23f * M,
                    2.6f,
                    drum - 22.4f * M,
                    0f,
                    drum - 23.2f * M,
                    -2.6f,
                    drum - 22.4f * M,
                )
            }
            part("taj_finial", 0f, drum - 24.2f * M)
        }

    private fun chhatri() =
        cutout("taj_chhatri", Ink.WALL, Ink.RANGE_SHADE, lift = 0.25f) {
            print(tone = 0.45f, light = 0.40f) { box(-3.6f * M, -5.4f * M, 3.6f * M, 1f) }
            for (i in -2..2) print(tone = 0.04f, light = 0.54f) { box(i * 1.72f * M - 1.1f, -5.6f * M, i * 1.72f * M + 1.1f, 1f) }
            sheet(light = 0.54f, foot = 0.48f, lift = 0.2f, crisp = false) {
                polygon(
                    -4.6f * M,
                    -5.2f * M,
                    -4f * M,
                    -6.2f * M,
                    4f * M,
                    -6.2f * M,
                    4.6f * M,
                    -5.2f * M,
                )
            }
            sheet(light = 0.55f, foot = 0.49f, lift = 0.2f, crisp = false) { onion(3.7f * M, -6.2f * M, 7f * M) }
            print(tone = 0.14f, light = 0.44f) {
                onion(3.7f * M, -6.2f * M, 7f * M)
                op(Path().apply { onion(3.7f * M, -6.2f * M, 7f * M, to = 0.5f) }, Path.Op.DIFFERENCE)
                op(Path().apply { box(0f, -14f * M, 6f * M, -6.2f * M) }, Path.Op.INTERSECT)
            }
            part("taj_finial", 0f, -13f * M, scale = 0.42f)
        }

    /** A tapering shaft in three stages, each ended by a balcony, below a small pavilion. */
    private fun minaret() =
        cutout("taj_minaret", Ink.WALL, Ink.RANGE_SHADE, lift = 0.35f) {
            val top = -34f * M
            sheet(light = 0.54f, foot = 0.51f, crisp = false) { polygon(-2.9f * M, 2f, -2.0f * M, top, 2.0f * M, top, 2.9f * M, 2f) }
            print(tone = 0.16f, light = 0.44f, foot = 0.43f) { polygon(0.9f * M, 2f, 0.6f * M, top, 2.0f * M, top, 2.9f * M, 2f) }
            for (course in 1..16) strip(0.25f, tone = 0.45f, light = 0.46f) { line(-2.6f * M, course * top / 17f, 2.6f * M, course * top / 17f) }
            for (stage in 1..3) {
                val y = top * stage / 3f
                val reach = (3.7f - stage * 0.25f) * M
                sheet(light = 0.55f, foot = 0.46f, lift = 0.25f, crisp = false) {
                    polygon(
                        -reach,
                        y - 2.6f,
                        reach,
                        y - 2.6f,
                        reach * 0.72f,
                        y + 4.4f,
                        -reach * 0.72f,
                        y + 4.4f,
                    )
                }
                strip(0.6f, tone = 0.2f, light = 0.50f) { line(-reach, y - 5.4f, reach, y - 5.4f) }
            }
            part("taj_chhatri", 0f, top - 2f, scale = 0.62f)
        }

    /** The monument mirrored in still water: a pale silhouette broken by ripples. */
    private fun reflection() =
        cutout("taj_reflection", Ink.WALL, Ink.WATER_1, lift = 0f) {
            val shape =
                Path().apply {
                    val squash = 0.52f

                    fun y(metres: Float) = metres * M * squash
                    box(-47.7f * M, 0f, 47.7f * M, y(6f))
                    union({ box(-28.5f * M, 0f, 28.5f * M, y(27f)) }, { box(-10.4f * M, 0f, 10.4f * M, y(32.6f)) })
                    union({
                        moveTo(-9.6f * M, y(27f))
                        cubicTo(-12.4f * M, y(42f), -11.2f * M, y(50f), 0f, y(60f))
                        cubicTo(11.2f * M, y(50f), 12.4f * M, y(42f), 9.6f * M, y(27f))
                        close()
                    })
                    for (side in intArrayOf(-1, 1)) {
                        union(
                            { box(side * 45.2f * M - 2.4f * M, 0f, side * 45.2f * M + 2.4f * M, y(46f)) },
                            { box(side * 35.4f * M - 2f * M, 0f, side * 35.4f * M + 2f * M, y(40f)) },
                            { box(side * 15.4f * M - 3.4f * M, 0f, side * 15.4f * M + 3.4f * M, y(38f)) },
                        )
                    }
                }
            val random = SeededRandom(8)
            for ((soft, tone) in listOf(2.2f to 0.62f, 0.8f to 0.40f)) {
                sheet(tone = tone, light = 0.51f, lift = 0f, crisp = false, dissolve = 0.7f, soft = soft) {
                    addPath(shape)
                    var y = 5f
                    val gaps = Path()
                    while (y < 120f) {
                        gaps.addRect(-170f, y, 170f, y + random.range(0.8f, 2f) + y * 0.018f, Path.Direction.CW)
                        y += random.range(4f, 8f)
                    }
                    op(gaps, Path.Op.DIFFERENCE)
                }
            }
        }

    /** Red sandstone with marble bands and three white domes. */
    private fun mosque() =
        cutout("taj_mosque", Ink.ROOF, Ink.WALL, lift = 0.5f) {
            val wall = -46f
            for ((x, size) in listOf(-38f to 0.72f, 38f to 0.72f, 0f to 1f)) part("mosque_dome", x, wall - if (x == 0f) 7f else 0f, scale = size, behind = true)
            sheet(light = 0.51f, foot = 0.46f, crisp = false) { box(-66f, wall, 66f, 8f) }
            print(tone = 0f, light = 0.41f) { box(52f, wall, 66f, 8f) }
            print(tone = 0.8f, light = 0.50f) { box(-66f, wall + 1f, 66f, wall + 2.6f) }
            for (side in intArrayOf(-1, 1)) {
                print(tone = 0f, light = 0.30f, foot = 0.36f) { iwan(side * 38f, 11f, wall + 9f, 4f) }
                strip(0.7f, tone = 0.8f, light = 0.50f) { box(side * 38f - 14f, wall + 5f, side * 38f + 14f, 4f) }
            }
            sheet(light = 0.54f, foot = 0.48f, lift = 0.35f, crisp = false) { box(-20f, wall - 12f, 20f, 8f) }
            strip(1f, tone = 0.85f, light = 0.51f) { box(-17f, wall - 9f, 17f, 6f) }
            print(tone = 0f, light = 0.28f, foot = 0.36f) { iwan(0f, 13f, wall - 4f, 6f) }
            for (x in floatArrayOf(-66f, 66f)) {
                sheet(light = 0.50f, foot = 0.45f, lift = 0.2f, crisp = false) { box(x - 5f, wall - 5f, x + 5f, 8f) }
                part("mosque_dome", x, wall - 4f, scale = 0.3f)
            }
        }

    private fun mosqueDome() =
        cutout("mosque_dome", Ink.WALL, Ink.RANGE_SHADE, lift = 0.35f) {
            sheet(light = 0.52f, foot = 0.47f, crisp = false) { box(-16f, -8f, 16f, 8f) }
            sheet(light = 0.55f, foot = 0.49f, lift = 0.3f, crisp = false) { onion(18f, -7f, 36f) }
            print(tone = 0.14f, light = 0.44f) {
                onion(18f, -7f, 36f)
                op(Path().apply { onion(18f, -7f, 36f, to = 0.45f) }, Path.Op.DIFFERENCE)
                op(Path().apply { box(0f, -44f, 30f, -7f) }, Path.Op.INTERSECT)
            }
            part("taj_finial", 0f, -42f, scale = 0.5f)
        }

    /** One bay of the river terrace. */
    private fun terrace() =
        cutout("taj_terrace", Ink.ROOF, Ink.WALL, lift = 0.5f) {
            sheet(light = 0.49f, foot = 0.42f, crisp = false) { box(-51f, -28f, 51f, 8f) }
            for (i in -2..2) {
                strip(0.6f, tone = 0.7f, light = 0.46f) { box(i * 20.4f - 8f, -21f, i * 20.4f + 8f, 6f) }
                print(tone = 0f, light = 0.36f, foot = 0.40f) { iwan(i * 20.4f, 5.6f, -18f, 6f) }
            }
            print(tone = 0.75f, light = 0.50f) { box(-51f, -25f, 51f, -23.6f) }
            sheet(light = 0.55f, foot = 0.50f, lift = 0.25f, crisp = false) { box(-51f, -31f, 51f, -26.4f) }
        }

    private fun palm(
        id: String,
        seed: Int,
        height: Float,
    ) = cutout(id, Ink.PINE, Ink.TRUNK, lift = 0.5f) {
        val random = SeededRandom(seed)
        val lean = random.range(-14f, 14f)
        strip(4f, tone = 1f, light = 0.48f) {
            moveTo(0f, 6f)
            quadTo(-lean * 0.3f, -height * 0.5f, lean, -height)
        }
        for (i in 1..15) {
            val t = i / 16f
            val x = lean * t * t
            strip(0.5f, tone = 1f, light = 0.38f) { line(x - 2.2f, -height * t, x + 2.2f, -height * t - 1.4f) }
        }
        for (ring in 0..1) {
            sheet(light = 0.42f + ring * 0.10f, foot = 0.38f + ring * 0.07f, lift = 0.3f, crisp = false) {
                val fronds = 11 - ring * 2
                for (i in 0 until fronds) {
                    val angle = Math.PI * (-0.18 + 1.36 * (i + 0.5) / fronds) + random.range(-0.08f, 0.08f)
                    frond(lean, -height, angle, height * random.range(0.27f, 0.36f) * (1f - ring * 0.12f))
                }
            }
        }
    }

    /** A feathered leaf that arches under its own weight. */
    private fun Path.frond(
        x: Float,
        y: Float,
        angle: Double,
        length: Float,
    ) {
        val dx = kotlin.math.cos(angle).toFloat() * length
        val dy = -kotlin.math.sin(angle).toFloat() * length
        val steps = 11

        fun rib(t: Float) = x + dx * t to y + dy * t + length * 0.42f * t * t
        moveTo(x, y)
        for (side in intArrayOf(-1, 1)) {
            for (step in 0..steps) {
                val i = if (side < 0) step else steps - step
                val t = i / steps.toFloat()
                val (rx, ry) = rib(t)
                val (nx, ny) = rib((t + 0.06f).coerceAtMost(1.06f))
                val wide = length * 0.13f * kotlin.math.sin(Math.PI * (0.12 + 0.86 * t)).toFloat()
                // Leaflets hang towards the tip.
                lineTo(rx + side * (ny - ry) * 0.2f, ry + side * 0.4f)
                lineTo(nx + (nx - rx) * 0.8f, ny + if (side < 0) -wide * 0.35f else wide)
            }
        }
        close()
    }

    private fun cypress() =
        cutout("cypress", Ink.PINE, Ink.TRUNK, lift = 0.45f) {
            val random = SeededRandom(6)
            strip(2.6f, tone = 1f, light = 0.44f) { line(0f, 6f, 0f, -8f) }
            for (tier in 0..1) {
                sheet(light = 0.43f + tier * 0.09f, foot = 0.38f + tier * 0.05f, lift = 0.3f, crisp = false) {
                    repeat(60) {
                        val t = random.nextFloat()
                        val wide = 9.6f * kotlin.math.sin(Math.PI * (0.08 + 0.86 * t)).toFloat() * (1f - tier * 0.2f)
                        val x = random.range(-1f, 1f) * wide - tier * 1.6f
                        val y = -6f - (1f - t) * 86f
                        polygon(x - 2f, y + 3f, x, y - random.range(4f, 8f), x + 2f, y + 3f)
                    }
                }
            }
        }

    /** A flat country boat with its ferryman standing at the stern. */
    private fun riverBoat() =
        cutout("river_boat", Ink.WOOD, Ink.WALL, lift = 0.35f) {
            strip(0.9f, tone = 0f, light = 0.40f) { line(-23f, -44f, -40f, 6f) }
            print(tone = 0.95f, light = 0.50f, foot = 0.44f) { blob(-27f, -12f, -28f, -30f, -25f, -35f, -21f, -34f, -20f, -26f, -21f, -12f) }
            print(tone = 0f, light = 0.30f) { disc(-24f, -39f, 3.1f) }
            // Bamboo awning.
            sheet(tone = 0.55f, light = 0.50f, foot = 0.42f, lift = 0.25f, crisp = false) {
                moveTo(-10f, -8f)
                quadTo(-9f, -26f, 6f, -26f)
                quadTo(21f, -26f, 22f, -8f)
                close()
            }
            for (i in 0..4) strip(0.4f, tone = 0.1f, light = 0.38f) { line(-6f + i * 6f, -24f + kotlin.math.abs(i - 2) * 1.6f, -6f + i * 6f, -8f) }
            sheet(light = 0.48f, foot = 0.36f) {
                moveTo(-46f, -15f)
                quadTo(-20f, -6f, 4f, -6f)
                quadTo(28f, -6f, 50f, -17f)
                quadTo(38f, 2f, 26f, 5f)
                lineTo(-26f, 5f)
                quadTo(-38f, 1f, -46f, -15f)
                close()
            }
            strip(0.6f, tone = 0.4f, light = 0.42f) {
                moveTo(-44f, -12f)
                quadTo(-20f, -3f, 4f, -3f)
                quadTo(28f, -3f, 47f, -13.6f)
            }
            part("glow_small", 6f, -17f)
        }

    private fun sari() =
        listOf(
            cutout("taj_finial", Ink.ACCENT_2, Ink.DARK, lift = 0.15f) {
                strip(1.3f, tone = 0.2f, light = 0.46f) { line(0f, 3f, 0f, -27f) }
                print(tone = 0.05f, light = 0.51f) {
                    disc(0f, -4f, 3.2f)
                    disc(0f, -12f, 2.3f)
                    disc(0f, -18f, 1.6f)
                }
                strip(1f, tone = 0.1f, light = 0.52f) { arcTo(-3.4f, -30f, 3.4f, -23f, 20f, 140f, true) }
            },
            cutout("walker_sari", Ink.ACCENT_1, Ink.ACCENT_2, lift = 0.22f) {
                part("shin", -0.6f, -10f, Motion.SWING, behind = true, swing = 0.22f, phase = 0.5f)
                part("shin", 0.4f, -10f, Motion.SWING, behind = true, swing = 0.22f)
                sheet(light = 0.53f, foot = 0.44f, crisp = false) {
                    blob(-0.4f, -37.4f, 2.6f, -36f, 2.6f, -29f, 2.9f, -20f, 5f, -3.4f, -5f, -3.4f, -3.2f, -20f, -2.6f, -29f, -2.8f, -36f)
                }
                // The pallu crosses the shoulder and hangs behind.
                print(tone = 0.25f, light = 0.45f) { polygon(1.8f, -36f, -2.8f, -28f, -6f, -12f, -4f, -11f, -0.6f, -26f) }
                print(tone = 1f, light = 0.50f) { polygon(-6f, -12f, -4f, -11f, -4.2f, -9.8f, -6.4f, -10.8f) }
                print(tone = 0.95f, light = 0.48f) { polygon(-5f, -5f, 4.9f, -5f, 5f, -3.6f, -5f, -3.6f) }
                part("head_long", 0.4f, -37.4f, ink = Ink.SKIN)
                part("umbrella", 4.4f, -30f, inRain = true)
                part("forearm", 0.4f, -31f, Motion.SWING, swing = 0.2f, ink = Ink.SKIN)
            },
        )
}
