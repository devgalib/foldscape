package app.foldscape.themes.art

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF
import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.art.Cutout
import app.foldscape.engine.paper.art.Motion
import app.foldscape.engine.paper.art.Part
import app.foldscape.engine.paper.art.blob
import app.foldscape.engine.paper.art.box
import app.foldscape.engine.paper.art.cutout
import app.foldscape.engine.paper.art.disc
import app.foldscape.engine.paper.art.line
import app.foldscape.engine.paper.art.polygon

/**
 * Oia on Santorini.
 *
 * Lime-washed cubes and barrel vaults with soft edges, cobalt domes on low drums, open belfries,
 * and a round mill with twelve triangular sails. Colour is kept to doors, domes and bougainvillea.
 */
internal object AegeanArt {
    val all: List<Cutout> =
        listOf(
            cube("oia_a", width = 58f, height = 40f, seed = 3, vault = false),
            cube("oia_b", width = 44f, height = 34f, seed = 9, vault = true),
            cube("oia_c", width = 72f, height = 30f, seed = 14, vault = false),
            cube("oia_d", width = 36f, height = 46f, seed = 21, vault = true),
            church(),
            dome(),
            belfry(),
            bell(),
            door(),
            porthole(),
            mill(),
            thatch(),
            sails(),
            caldera("caldera_a", seed = 5, width = 260f, height = 150f),
            caldera("caldera_b", seed = 18, width = 210f, height = 120f),
            parapet(),
            bougainvillea("bougain_a", seed = 4, reach = 40f, height = 50f),
            bougainvillea("bougain_b", seed = 12, reach = 28f, height = 34f),
            pot(),
            caique(),
            olive(),
        ) + donkey()

    private fun Path.arch(
        x: Float,
        half: Float,
        top: Float,
        bottom: Float,
    ) {
        moveTo(x - half, bottom)
        lineTo(x - half, top + half)
        arcTo(RectF(x - half, top, x + half, top + half * 2f), 180f, 180f)
        lineTo(x + half, bottom)
        close()
    }

    /** A dwelling: a soft-cornered cube or a barrel vault, with a small courtyard wall and steps. */
    private fun cube(
        id: String,
        width: Float,
        height: Float,
        seed: Int,
        vault: Boolean,
    ) = cutout(id, Ink.WALL, Ink.ACCENT_3, lift = 0.45f) {
        val random = SeededRandom(seed)
        val half = width / 2f
        val side = half * 0.62f
        sheet(light = 0.54f, foot = 0.48f, crisp = false) {
            if (vault) {
                moveTo(-half, 8f)
                lineTo(-half, -height + half * 0.55f)
                quadTo(-half, -height - 2f, 0f, -height - 2f)
                quadTo(half, -height - 2f, half, -height + half * 0.55f)
                lineTo(half, 8f)
                close()
            } else {
                box(-half, -height, half, 8f, 2.4f)
            }
        }
        // The side turned from the sun is blue-grey, never black: white walls light each other.
        print(tone = 0.10f, light = 0.44f, foot = 0.42f) {
            if (vault) {
                moveTo(side, 8f)
                lineTo(side, -height + 2f)
                quadTo(half, -height + 3f, half, -height + half * 0.55f)
                lineTo(half, 8f)
                close()
            } else {
                box(side, -height + 0.6f, half, 8f, 1.6f)
            }
        }
        if (!vault) print(tone = 0.03f, light = 0.58f) { box(-half + 1f, -height, half - 1f, -height + 2f, 1f) }
        val at = random.range(-0.45f, 0f) * half
        part("oia_door", at, 5f, scale = 0.92f)
        part("oia_window", at + half * 0.55f, -height * 0.42f)
        if (width > 50f) part("oia_window", at - half * 0.45f, -height * 0.42f)
        if (vault) part("oia_window", 0f, -height * 0.76f, scale = 0.7f)
        // Low wall in front.
        sheet(light = 0.52f, foot = 0.46f, lift = 0.35f, crisp = false) { box(-half - 5f, -7f, at - 8f, 9f, 2f) }
        if (!vault) {
            sheet(light = 0.50f, foot = 0.45f, lift = 0.3f, crisp = false) {
                polygon(
                    half - 2f,
                    8f,
                    half - 2f,
                    -14f,
                    half + 4f,
                    -14f,
                    half + 4f,
                    -7f,
                    half + 10f,
                    -7f,
                    half + 10f,
                    0f,
                    half + 16f,
                    0f,
                    half + 16f,
                    8f,
                )
            }
        }
        if (random.nextFloat() <
            0.6f
        ) {
            sheet(light = 0.52f, foot = 0.46f, lift = 0.3f, crisp = false) { box(-half * 0.7f, -height - 9f, -half * 0.7f + 6f, -height + 1f, 1.6f) }
        }
    }

    private fun door() =
        cutout("oia_door", Ink.ACCENT_3, Ink.WALL, lift = 0.1f) {
            print(tone = 0.9f, light = 0.44f) { arch(0f, 6f, -22f, 2f) }
            print(tone = 0f, light = 0.50f, foot = 0.44f) { arch(0f, 4.6f, -20f, 2f) }
            strip(0.5f, tone = 0f, light = 0.34f) { line(0f, -19.6f, 0f, 2f) }
        }

    private fun porthole() =
        cutout("oia_window", Ink.GLASS, Ink.ACCENT_3, lift = 0.1f) {
            print(tone = 1f, light = 0.50f) { box(-4f, -5f, 4f, 5f, 0.8f) }
            print(tone = 0f, light = 0.50f) { box(-2.9f, -3.9f, 2.9f, 3.9f) }
            strip(0.7f, tone = 1f, light = 0.52f) {
                line(0f, -4f, 0f, 4f)
                line(-3f, 0f, 3f, 0f)
            }
            part("glow_small", 0f, 0f, scale = 0.85f)
        }

    private fun church() =
        cutout("oia_church", Ink.WALL, Ink.ACCENT_3, lift = 0.55f) {
            part("oia_dome", 2f, -52f, behind = true)
            sheet(light = 0.54f, foot = 0.48f, crisp = false) { box(-40f, -50f, 44f, 8f, 3f) }
            print(tone = 0.10f, light = 0.44f, foot = 0.42f) { box(28f, -49.4f, 44f, 8f, 2f) }
            // A shallow arched gable faces the terrace.
            sheet(light = 0.55f, foot = 0.49f, lift = 0.4f, crisp = false) {
                moveTo(-30f, 8f)
                lineTo(-30f, -38f)
                quadTo(-27f, -60f, -7f, -62f)
                quadTo(13f, -60f, 16f, -38f)
                lineTo(16f, 8f)
                close()
            }
            part("oia_door", -7f, 5f, scale = 1.35f)
            print(tone = 0.7f, light = 0.42f) { disc(-7f, -42f, 5f) }
            print(tone = 1f, light = 0.36f) { disc(-7f, -42f, 3.6f) }
            part("oia_window", 34f, -22f, scale = 0.9f)
            part("oia_belfry", -47f, 6f)
        }

    /** A cobalt dome on a white drum. Bands of light turn the flat disc into a sphere. */
    private fun dome() =
        cutout("oia_dome", Ink.ACCENT_3, Ink.WALL, lift = 0.45f) {
            strip(1.3f, tone = 1f, light = 0.53f) {
                line(0f, -46f, 0f, -60f)
                line(-4.6f, -55f, 4.6f, -55f)
            }
            sheet(tone = 0.98f, light = 0.53f, foot = 0.49f, crisp = false) { box(-31f, -15f, 31f, 8f, 1.5f) }
            print(tone = 0.88f, light = 0.45f) { box(17f, -15f, 31f, 8f, 1f) }
            for (i in -2..2) print(tone = 0f, light = 0.34f) { arch(i * 11.6f, 2.5f, -11f, 2f) }
            sheet(light = 0.51f, foot = 0.44f, lift = 0.4f, crisp = false) { half(33f, 0f) }
            print(tone = 0f, light = 0.40f, foot = 0.36f) { crescent() }
            print(tone = 0f, light = 0.58f, foot = 0.51f) {
                moveTo(-25f, -21f)
                quadTo(-21f, -40f, -5f, -44f)
                quadTo(-15f, -34f, -17f, -19f)
                close()
            }
            print(tone = 0.95f, light = 0.54f) { box(-34f, -16.6f, 34f, -13.6f, 1f) }
        }

    private fun Path.half(
        radius: Float,
        x: Float,
    ) {
        moveTo(x - radius, -14f)
        cubicTo(x - radius, -14f - radius * 0.60f, x - radius * 0.58f, -14f - radius * 1.03f, x, -14f - radius * 1.03f)
        cubicTo(x + radius * 0.58f, -14f - radius * 1.03f, x + radius, -14f - radius * 0.60f, x + radius, -14f)
        close()
    }

    private fun Path.crescent() {
        half(33f, 0f)
        op(Path().apply { addOval(RectF(-58f, -62f, 20f, 26f), Path.Direction.CW) }, Path.Op.DIFFERENCE)
    }

    /** A wall belfry with three open arches, two below and one above. */
    private fun belfry() =
        cutout("oia_belfry", Ink.WALL, Ink.ACCENT_3, lift = 0.45f) {
            strip(1.2f, tone = 0.5f, light = 0.46f) {
                line(0f, -100f, 0f, -113f)
                line(-4f, -109f, 4f, -109f)
            }
            sheet(light = 0.54f, foot = 0.48f, crisp = false) {
                moveTo(-17f, 4f)
                lineTo(-17f, -74f)
                quadTo(-12f, -76f, -10f, -84f)
                quadTo(-8f, -99f, 0f, -101f)
                quadTo(8f, -99f, 10f, -84f)
                quadTo(12f, -76f, 17f, -74f)
                lineTo(17f, 4f)
                close()
                punch { arch(-7.6f, 4.8f, -69f, -46f) }
                punch { arch(7.6f, 4.8f, -69f, -46f) }
                punch { arch(0f, 4.4f, -94f, -78f) }
            }
            print(tone = 0.10f, light = 0.44f) { box(12.6f, -73f, 17f, 4f) }
            print(tone = 0.2f, light = 0.46f) { box(-18.4f, -42f, 18.4f, -39f, 1f) }
            for ((x, y) in listOf(-7.6f to -63f, 7.6f to -63f, 0f to -88.6f)) part("oia_bell", x, y)
        }

    private fun bell() =
        cutout("oia_bell", Ink.ACCENT_2, Ink.DARK, lift = 0.1f) {
            print(tone = 0.45f, light = 0.42f) { polygon(-1.4f, -1.6f, 1.4f, -1.6f, 2.4f, 5f, 3.6f, 7.4f, -3.6f, 7.4f, -2.4f, 5f) }
            print(tone = 0.1f, light = 0.46f) { polygon(-1f, -1f, 0f, -1f, -0.8f, 6.4f, -2.8f, 6.8f) }
        }

    private fun mill() =
        cutout("oia_mill", Ink.WALL, Ink.WOOD, lift = 0.5f) {
            sheet(light = 0.54f, foot = 0.49f, crisp = false) { polygon(-27f, 8f, -22f, -74f, 22f, -74f, 27f, 8f) }
            print(tone = 0.08f, light = 0.48f, foot = 0.45f) { polygon(4f, 8f, 3f, -74f, 13f, -74f, 16f, 8f) }
            print(tone = 0.12f, light = 0.42f, foot = 0.40f) { polygon(16f, 8f, 13f, -74f, 22f, -74f, 27f, 8f) }
            part("oia_door", -3f, 5f, scale = 1.05f)
            part("oia_window", -4f, -36f, scale = 0.8f)
            part("oia_window", 3f, -60f, scale = 0.65f)
            part("oia_thatch", 0f, -72f)
        }

    private fun thatch() =
        cutout("oia_thatch", Ink.WOOD, Ink.ACCENT_2, lift = 0.35f) {
            sheet(tone = 0.45f, light = 0.51f, foot = 0.42f, crisp = false) { polygon(-26f, 2f, -13f, -20f, 0f, -34f, 13f, -20f, 26f, 2f) }
            print(tone = 0.2f, light = 0.38f) { polygon(9f, 2f, 0f, -34f, 13f, -20f, 26f, 2f) }
            for (i in -6..6) strip(0.4f, tone = 0.1f, light = 0.38f) { line(0f, -33f, i * 4f, 2f) }
        }

    /** Ten spars braced by a rim of rope, some with a furled triangular sail. */
    private fun sails() =
        cutout("oia_sails", Ink.WOOD, Ink.WALL, lift = 0.3f) {
            for (i in 0 until 10) {
                val turn = Matrix().apply { setRotate(i * 36f + 9f) }
                if (i % 5 != 3) {
                    sheet(tone = 0.98f, light = 0.52f, foot = 0.47f, lift = 0.3f, crisp = false) {
                        polygon(0f, -13f, 0.6f, -48f, 11f, -36f)
                        transform(turn)
                    }
                }
                strip(0.9f, tone = 0f, light = 0.38f) {
                    line(0f, 0f, 0f, -51f)
                    transform(turn)
                }
            }
            strip(0.35f, tone = 0.2f, light = 0.36f) {
                for (i in 0 until 10) {
                    val a = Math.toRadians(i * 36.0 + 9.0)
                    val b = Math.toRadians(i * 36.0 + 45.0)
                    line(
                        50f * kotlin.math.sin(a).toFloat(),
                        -50f * kotlin.math.cos(a).toFloat(),
                        50f * kotlin.math.sin(b).toFloat(),
                        -50f * kotlin.math.cos(b).toFloat(),
                    )
                }
            }
            sheet(tone = 0f, light = 0.40f, lift = 0.3f) { disc(0f, 0f, 3f) }
        }

    /** The caldera wall: beds of pumice, lava and red scoria, seen edge on. */
    private fun caldera(
        id: String,
        seed: Int,
        width: Float,
        height: Float,
    ) = cutout(id, Ink.RANGE, Ink.HILL_1, lift = 0.7f) {
        val random = SeededRandom(seed)
        val crest = List(27) { i -> -width + i * width / 13f to -height * (1f - kotlin.math.abs(i / 13f - 1f).let { it * it * it }) + random.range(-5f, 5f) }

        fun Path.bed(drop: Float) {
            moveTo(-width, 40f)
            for ((x, y) in crest) lineTo(x, y + drop + random.range(-2.5f, 2.5f))
            lineTo(width, 40f)
            close()
        }
        sheet(tone = 0.55f, light = 0.52f, foot = 0.48f, crisp = false) { bed(0f) }
        for ((i, bed) in listOf(0.1f to 0.44f, 0.62f to 0.50f, 0.15f to 0.38f, 0.4f to 0.47f, 0f to 0.36f, 0.3f to 0.45f).withIndex()) {
            print(tone = bed.first, light = bed.second) { bed(height * (0.10f + i * 0.135f)) }
        }
        // Gullies cut through every bed.
        repeat(20) {
            val x = random.range(-0.95f, 0.95f) * width
            val top = -height * random.range(0.35f, 0.9f)
            val span = random.range(5f, 15f)
            print(tone = 0.1f, light = random.range(0.38f, 0.46f)) { polygon(x, top, x + span, 40f, x + span * 0.3f, 40f, x - 2f, top * 0.4f) }
        }
    }

    private fun parapet() =
        cutout("oia_parapet", Ink.WALL, Ink.RANGE_SHADE, lift = 0.5f) {
            sheet(light = 0.51f, foot = 0.45f, crisp = false) { box(-51f, -17f, 51f, 6f) }
            for (i in -2..2) print(tone = 0.16f, light = 0.40f) { arch(i * 20.4f, 6f, -12f, 4f) }
            sheet(light = 0.56f, foot = 0.52f, lift = 0.25f, crisp = false) { box(-51f, -20.6f, 51f, -15.8f, 2f) }
        }

    /** A cascade of papery bracts over dark leaves. */
    private fun bougainvillea(
        id: String,
        seed: Int,
        reach: Float,
        height: Float,
    ) = cutout(id, Ink.LEAF_3, Ink.PINE, lift = 0.45f) {
        val random = SeededRandom(seed)

        fun mass(
            count: Int,
            small: Float,
            large: Float,
            scale: Float,
        ): Path.() -> Unit =
            {
                repeat(count) {
                    val across = random.range(-1f, 1f)
                    val arch = (1f - across * across) * height * 0.62f
                    val x = across * reach * scale
                    val y = 5f - random.nextFloat().let { 1f - it * it } * (arch * 1.45f + height * 0.12f) * scale
                    val r = random.range(small, large)
                    val start = random.nextFloat() * 6f
                    for (i in 0..5) {
                        val angle = start + i * 1.0472f
                        val rr = r * if (i % 2 == 0) 1f else 0.62f
                        val px = x + rr * kotlin.math.cos(angle)
                        val py = y + rr * kotlin.math.sin(angle)
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
            }
        sheet(tone = 0.95f, light = 0.44f, foot = 0.38f, crisp = false, draw = mass(120, 4f, 8f, 1f))
        sheet(tone = 0.06f, light = 0.45f, foot = 0.42f, lift = 0.35f, crisp = false, draw = mass(120, 2.4f, 5f, 0.96f))
        sheet(tone = 0f, light = 0.56f, foot = 0.50f, lift = 0.25f, crisp = false, draw = mass(90, 1.7f, 3.6f, 0.88f))
    }

    private fun pot() =
        cutout("oia_pot", Ink.ACCENT_1, Ink.LEAF_1, lift = 0.35f) {
            val random = SeededRandom(5)
            sheet(tone = 1f, light = 0.50f, foot = 0.42f, crisp = false) {
                repeat(22) {
                    val x = random.range(-11f, 11f)
                    polygon(x * 0.25f - 0.8f, -17f, x, -20f - random.range(6f, 20f), x * 0.25f + 0.8f, -17f)
                }
            }
            sheet(light = 0.52f, foot = 0.42f, crisp = false) { blob(-8f, -18f, 8f, -18f, 10.6f, -9f, 6f, 4f, -6f, 4f, -10.6f, -9f) }
            print(tone = 0f, light = 0.40f) { polygon(3f, -17f, 8f, -17f, 10f, -9f, 6f, 4f, 2f, 4f) }
            sheet(light = 0.54f, lift = 0.2f, crisp = false) { box(-9.4f, -20.4f, 9.4f, -16.6f, 1.4f) }
        }

    /** A double-ended wooden fishing boat. */
    private fun caique() =
        cutout("caique", Ink.WALL, Ink.ACCENT_3, lift = 0.35f) {
            strip(1f, tone = 0.3f, light = 0.34f) { line(6f, -10f, 6f, -46f) }
            strip(0.5f, tone = 0.3f, light = 0.34f) {
                line(6f, -45f, 37f, -14f)
                line(6f, -45f, -33f, -12f)
            }
            sheet(light = 0.51f, foot = 0.46f, crisp = false) { box(-20f, -25f, -3f, -8f, 1.5f) }
            print(tone = 1f, light = 0.48f) { box(-22f, -27f, -1f, -24f, 1f) }
            part("cab_window", -11.6f, -17f, scale = 0.7f)
            sheet(light = 0.54f, foot = 0.44f) {
                moveTo(-38f, -16f)
                cubicTo(-22f, -7f, 22f, -7f, 41f, -19f)
                cubicTo(37f, -6f, 30f, 3f, 24f, 5f)
                lineTo(-23f, 5f)
                cubicTo(-31f, 2f, -36f, -6f, -38f, -16f)
                close()
            }
            strip(2f, tone = 1f, light = 0.50f) {
                moveTo(-37f, -13.4f)
                cubicTo(-22f, -5f, 22f, -5f, 40f, -16f)
            }
            print(tone = 0.1f, light = 0.36f) { polygon(-32f, 0.6f, 29f, 0.6f, 24f, 5f, -23f, 5f) }
            part("glow_small", 6f, -46f)
        }

    /** Gnarled and silver-leaved. */
    private fun olive() =
        cutout("olive", Ink.LEAF_1, Ink.TRUNK, lift = 0.5f) {
            val random = SeededRandom(31)
            sheet(tone = 1f, light = 0.50f, foot = 0.42f, crisp = false) {
                blob(-7f, 6f, -5f, -8f, -8f, -20f, -16f, -32f, -12f, -34f, -3f, -24f, 4f, -34f, 13f, -42f, 16f, -39f, 7f, -24f, 5f, -10f, 8f, 6f)
            }
            for (tier in 0..2) {
                sheet(light = 0.40f + tier * 0.075f, foot = 0.37f + tier * 0.06f, lift = 0.35f, crisp = false) {
                    repeat(56 - tier * 12) {
                        val angle = random.nextFloat() * 6.283f
                        val radius = kotlin.math.sqrt(random.nextFloat()) * (1f - tier * 0.14f)
                        val x = -2f + kotlin.math.cos(angle) * radius * 38f
                        val y = -52f - tier * 3f + kotlin.math.sin(angle) * radius * 24f
                        val tilt = random.range(-1f, 1f) * 6f
                        val r = random.range(3f, 6.5f)
                        polygon(x - r, y + tilt * 0.4f, x, y - r * 0.55f, x + r, y - tilt * 0.4f, x, y + r * 0.6f)
                    }
                }
            }
        }

    private fun donkey(): List<Cutout> {
        fun leg(
            x: Float,
            phase: Float,
        ) = Part("donkey_leg", x, -17f, Motion.SWING, true, 1f, 0.36f, phase, 0f, null, null)
        return listOf(
            cutout("donkey", Ink.ROAD, Ink.ACCENT_1, lift = 0.25f) {
                for (part in listOf(leg(-11f, 0.5f), leg(9f, 0.25f), leg(-9f, 0f), leg(11f, 0.75f))) {
                    part(part.art, part.x, part.y, part.motion, part.behind, part.scale, part.swing, part.phase, ink = Ink.RANGE_SHADE)
                }
                sheet(tone = 0f, light = 0.34f, foot = 0.28f, crisp = false) {
                    blob(
                        -15f,
                        -30f,
                        -6f,
                        -31f,
                        6f,
                        -30.6f,
                        12f,
                        -34f,
                        16f,
                        -42f,
                        17f,
                        -51f,
                        19f,
                        -51f,
                        19.6f,
                        -43f,
                        25f,
                        -39f,
                        30f,
                        -33f,
                        28f,
                        -30.6f,
                        21f,
                        -33f,
                        17f,
                        -28f,
                        14f,
                        -18f,
                        4f,
                        -15.6f,
                        -8f,
                        -15f,
                        -15f,
                        -18f,
                    )
                }
                strip(1f, tone = 0f, light = 0.28f) { line(-15f, -29f, -18f, -22f, -17.4f, -15f) }
                // Blanket and wooden saddle.
                sheet(tone = 1f, light = 0.49f, foot = 0.43f, lift = 0.25f, crisp = false) { polygon(-8f, -32f, 7f, -32f, 9f, -19f, -10f, -19f) }
                print(tone = 0.4f, light = 0.54f) { box(-9.4f, -23f, 8.6f, -21.4f) }
            },
            cutout("donkey_leg", Ink.RANGE_SHADE, Ink.DARK, lift = 0.1f) {
                sheet(light = 0.48f, crisp = false) { polygon(-2f, -2f, 2f, -2f, 1.1f, 8f, 1.4f, 17f, -1.2f, 17f, -1f, 8f) }
            },
        )
    }
}
