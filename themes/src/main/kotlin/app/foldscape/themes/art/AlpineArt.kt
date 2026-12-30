package app.foldscape.themes.art

import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.core.lerp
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
 * Lauterbrunnen in the Bernese Oberland.
 *
 * A glacial trough with sheer limestone walls, the parish church with its octagonal helmet,
 * dark timber chalets on white stone bases, and the cog railway in yellow and green.
 */
internal object AlpineArt {
    val all: List<Cutout> =
        listOf(
            wall("rockwall_a", seed = 6, width = 250f, height = 390f),
            wall("rockwall_b", seed = 19, width = 210f, height = 300f),
            church(),
            helmet(),
            clock(),
        ) + chalet("chalet_a", half = 42f, storeys = 2) + chalet("chalet_b", half = 34f, storeys = 1) +
            listOf(shuttered(), geraniums(), cogTrain("cog_cab", cab = true), cogTrain("cog_coach", cab = false), paraglider()) + cow()

    /**
     * A sheer trough wall, highest and steepest on the right where the valley opens.
     *
     * The origin is the foot of the right edge. Vertical runs broken by a few ledges are what make
     * limestone look like limestone, so the face is built from upright flakes.
     */
    private fun wall(
        id: String,
        seed: Int,
        width: Float,
        height: Float,
    ) = cutout(id, Ink.RANGE, Ink.RANGE_SHADE, lift = 0.9f) {
        val random = SeededRandom(seed)
        val rim =
            List(24) { i ->
                val t = i / 23f
                -width + width * t to -height * (0.93f + 0.07f * t) + random.range(-7f, 5f) - 12f * kotlin.math.sin(t * 9f)
            }
        val edge =
            List(15) { i ->
                val t = i / 14f
                // Almost plumb for two thirds, then the scree cone.
                val out = if (t < 0.68f) t * 7f else 5f + (t - 0.68f) * 150f
                out + random.range(-3.5f, 3.5f) to rim.last().second * (1f - t) + 40f * t
            }
        sheet(light = 0.53f, foot = 0.49f, crisp = false) {
            moveTo(-width, 60f)
            for ((x, y) in rim) lineTo(x, y)
            for ((x, y) in edge) lineTo(x, y)
            lineTo(60f, 60f)
            close()
        }
        // Flakes, alternately in light and in shade.
        var x = -width + 4f
        while (x < 2f) {
            val span = random.range(6f, 21f)
            val top = lerp(-height * 0.93f, -height, (x + width) / width) + random.range(6f, 60f)
            val foot = -height * random.range(0.14f, 0.5f)
            val shade = random.nextFloat()
            print(tone = 0.15f + shade * 0.6f, light = lerp(0.54f, 0.43f, shade), foot = 0.485f) {
                polygon(
                    x,
                    top + random.range(-5f, 5f),
                    x + span * 0.6f,
                    top - random.range(2f, 9f),
                    x + span,
                    top + random.range(0f, 14f),
                    x + span * random.range(0.8f, 1.1f),
                    lerp(top, foot, 0.55f),
                    x + span * random.range(0.5f, 0.9f),
                    foot,
                    x + random.range(-2f, 4f),
                    lerp(top, foot, 0.7f),
                )
            }
            x += span * random.range(0.7f, 1.5f)
        }
        // Bedding planes: short, broken and slightly tilted, never a line across the whole face.
        repeat(30) {
            val y = -height * random.range(0.2f, 0.92f)
            val from = -width * random.range(0.04f, 1f)
            val to = (from + random.range(7f, 26f)).coerceAtMost(1f)
            val dip = random.range(-2f, 2f)
            print(tone = 0.6f, light = random.range(0.42f, 0.46f)) {
                polygon(
                    from,
                    y,
                    to,
                    y + dip,
                    to - 2f,
                    y + dip + 2.2f,
                    from + 3f,
                    y + random.range(2.5f, 5f),
                )
            }
        }
        // Where the wall meets its scree.
        repeat(10) {
            val at = -width * random.range(0f, 1f)
            val reach = random.range(14f, 34f)
            print(tone = 0.25f, light = 0.52f, foot = 0.5f) { polygon(at, -height * random.range(0.13f, 0.26f), at + reach, 50f, at - reach, 50f) }
        }
    }

    private fun church() =
        cutout("alpine_church", Ink.WALL, Ink.RANGE_SHADE, lift = 0.6f) {
            // Nave: shaded gable end and a long lit wall with round-headed windows.
            sheet(light = 0.51f, foot = 0.46f, crisp = false) { polygon(8f, 8f, 8f, -37f, 86f, -37f, 86f, 8f) }
            for (i in 0 until 4) {
                val x = 21f + i * 17.4f
                print(tone = 0.5f, light = 0.47f) { box(x - 4f, -30f, x + 4f, -7f, 4f) }
                part("arched", x, -17f, scale = 1.15f)
            }
            print(tone = 0.4f, light = 0.40f) { polygon(8f, 8f, 8f, 3f, 86f, 3f, 86f, 8f) }
            sheet(tone = 1f, light = 0.50f, foot = 0.41f, lift = 0.4f) { polygon(4f, -35f, 12f, -63f, 80f, -63f, 92f, -35f) }
            for (i in 1..5) strip(0.4f, tone = 1f, light = 0.38f) { line(5f + i * 1.2f, -35f - i * 4.6f, 91f - i * 2f, -35f - i * 4.6f) }
            // Tower, two faces.
            sheet(light = 0.54f, foot = 0.50f, lift = 0.6f, crisp = false) { polygon(-17f, 8f, -17f, -88f, 8f, -88f, 8f, 8f) }
            print(tone = 0f, light = 0.41f, foot = 0.38f) { polygon(8f, 8f, 8f, -88f, 16f, -87f, 16f, 8f) }
            for (y in floatArrayOf(-30f, -60f)) {
                print(tone = 0.35f, light = 0.46f) {
                    polygon(
                        -17.6f,
                        y,
                        8f,
                        y,
                        16.4f,
                        y + 0.6f,
                        16.4f,
                        y + 2f,
                        8f,
                        y + 1.6f,
                        -17.6f,
                        y + 1.6f,
                    )
                }
            }
            print(tone = 0.85f, light = 0.34f) { box(-9f, -14f, 1f, 6f, 5f) }
            part("arched", -4.5f, -41f, scale = 0.9f)
            part("arched", -4.5f, -80f, scale = 1.05f)
            part("church_clock", -4.5f, -67f)
            part("church_helmet", -0.5f, -87f)
        }

    /** An eight-sided spire: three visible faces that narrow to a gilded ball and cross. */
    private fun helmet() =
        cutout("church_helmet", Ink.RANGE_SHADE, Ink.ACCENT_2, lift = 0.4f) {
            strip(0.9f, tone = 1f, light = 0.52f) {
                line(0f, -74f, 0f, -90f)
                line(-3.4f, -85f, 3.4f, -85f)
            }
            print(tone = 1f, light = 0.55f) { disc(0f, -75f, 1.9f) }
            sheet(light = 0.51f, foot = 0.45f) { polygon(-19f, 1f, -11f, -13f, 0f, -75f, 11f, -13f, 19f, 1f) }
            print(tone = 0f, light = 0.56f, foot = 0.51f) { polygon(-19f, 1f, -11f, -13f, 0f, -75f, -4.6f, -13f, -7f, 1f) }
            print(tone = 0f, light = 0.38f, foot = 0.35f) { polygon(9f, 1f, 5.6f, -13f, 0f, -75f, 11f, -13f, 19f, 1f) }
        }

    private fun clock() =
        cutout("church_clock", Ink.DARK, Ink.ACCENT_2, lift = 0.1f) {
            print(tone = 1f, light = 0.48f) { disc(0f, 0f, 5.4f) }
            print(tone = 0.05f, light = 0.5f) { disc(0f, 0f, 4.7f) }
            strip(0.6f, tone = 1f, light = 0.56f) {
                line(0f, 0f, 0f, -3.8f)
                line(0f, 0f, 2.4f, 1.2f)
            }
        }

    /** Broad low gable, deep eaves, carved balconies under rows of geraniums. */
    private fun chalet(
        id: String,
        half: Float,
        storeys: Int,
    ): List<Cutout> {
        val eaves = -17f - storeys * 19f
        val ridge = eaves - half * 0.52f
        return listOf(
            cutout(id, Ink.WOOD, Ink.WALL, lift = 0.5f) {
                sheet(tone = 0.97f, light = 0.50f, foot = 0.45f, crisp = false) { box(-half, -17f, half, 8f) }
                sheet(light = 0.44f, foot = 0.49f, crisp = false) { polygon(-half, -16f, -half, eaves, 0f, ridge, half, eaves, half, -16f) }
                // Boards of slightly different age.
                val random = SeededRandom(half.toInt())
                var y = -17f
                while (y > ridge + 6f) {
                    val inside = if (y > eaves) half else half * (y - ridge) / (eaves - ridge)
                    print(tone = 0f, light = random.range(0.40f, 0.49f)) { box(-inside, y - 2.6f, inside, y) }
                    y -= 3f
                }
                print(tone = 0f, light = 0.34f) { box(-4.4f, -13f, 4.4f, 6f) }
                for (side in intArrayOf(-1, 1)) part("shuttered", side * half * 0.56f, -7f, scale = 0.9f)
                for (floor in 0 until storeys) {
                    val level = -17f - floor * 19f
                    val count = if (half > 40f) 3 else 2
                    for (i in 0 until count) part("shuttered", half * 0.6f * (i * 2f / (count - 1) - 1f), level - 10f)
                    sheet(tone = 0.02f, light = 0.40f, lift = 0.5f, crisp = false) { box(-half - 2f, level - 4.6f, half + 2f, level + 1f) }
                    for (i in 0..(half / 2.4f).toInt()) print(tone = 0f, light = 0.30f) { box(-half + i * 4.8f, level - 3.8f, -half + i * 4.8f + 1f, level) }
                    val boxes = (half / 13f).toInt()
                    for (i in 0 until boxes) part("geraniums", (i - (boxes - 1) / 2f) * 25f, level - 4.4f)
                }
                part("shuttered", 0f, eaves - half * 0.12f, scale = 0.72f)
                part("$id-roof", 0f, 0f)
            },
            cutout("$id-roof", Ink.ROOF, Ink.WOOD, lift = 0.5f) {
                val over = half + 11f
                val drop = 11f * 0.52f
                sheet(tone = 0.8f, light = 0.38f, crisp = false) {
                    polygon(
                        half * 0.3f,
                        ridge - 9f,
                        half * 0.3f,
                        ridge + 6f,
                        half * 0.48f,
                        ridge + 9f,
                        half * 0.48f,
                        ridge - 9f,
                    )
                }
                sheet(light = 0.53f, foot = 0.47f) {
                    polygon(
                        0f,
                        ridge - 6f,
                        -over,
                        eaves + drop - 6f,
                        -over,
                        eaves + drop - 1.6f,
                        0f,
                        ridge - 1f,
                        over,
                        eaves + drop - 1.6f,
                        over,
                        eaves + drop - 6f,
                    )
                }
                print(tone = 0.9f, light = 0.36f) {
                    polygon(
                        0f,
                        ridge - 1.4f,
                        -over,
                        eaves + drop - 2f,
                        -over + 1f,
                        eaves + drop + 0.4f,
                        0f,
                        ridge + 1.6f,
                        over - 1f,
                        eaves + drop + 0.4f,
                        over,
                        eaves + drop - 2f,
                    )
                }
            },
        )
    }

    private fun shuttered() =
        cutout("shuttered", Ink.GLASS, Ink.PINE, lift = 0.08f) {
            print(tone = 0.9f, light = 0.50f) {
                box(-7.2f, -4.8f, -3.6f, 4.8f)
                box(3.6f, -4.8f, 7.2f, 4.8f)
            }
            print(tone = 0f, light = 0.51f) { box(-3.4f, -4.8f, 3.4f, 4.8f) }
            strip(0.6f, tone = 1f, light = 0.62f) {
                line(0f, -4.8f, 0f, 4.8f)
                line(-3.4f, -1f, 3.4f, -1f)
            }
            part("glow_small", 0f, 0f, scale = 0.8f)
        }

    private fun geraniums() =
        cutout("geraniums", Ink.ACCENT_1, Ink.LEAF_1, lift = 0.1f) {
            val random = SeededRandom(7)
            repeat(
                16,
            ) { print(tone = 0.9f, light = random.range(0.42f, 0.52f)) { disc(random.range(-11f, 11f), random.range(-1.4f, 2.6f), random.range(0.8f, 1.7f)) } }
            repeat(
                26,
            ) { print(tone = 0f, light = random.range(0.48f, 0.62f)) { disc(random.range(-11f, 11f), random.range(-3f, 0.8f), random.range(0.6f, 1.2f)) } }
        }

    /** A cog-railway car: cream-yellow above, green below. */
    private fun cogTrain(
        id: String,
        cab: Boolean,
    ) = cutout(id, Ink.ACCENT_2, Ink.PINE, lift = 0.4f) {
        val nose = if (cab) 47f else 55f
        print(tone = 1f, light = 0.16f) { box(-50f, -10f, 50f, -5f) }
        sheet(light = 0.53f, foot = 0.47f) { polygon(-55f, -8f, -55f, -40f, nose, -40f, 55f, -24f, 55f, -8f) }
        print(tone = 1f, light = 0.48f, foot = 0.43f) { polygon(-55f, -20f, 55f, -20f, 55f, -8f, -55f, -8f) }
        print(tone = 0f, light = 0.60f) { box(-55f, -20.8f, 55f, -20f) }
        sheet(tone = 1f, light = 0.24f, lift = 0.2f, crisp = false) { polygon(-56f, -39f, -53f, -42.4f, nose - 3f, -42.4f, nose + 1f, -39f) }
        for (i in 0 until if (cab) 7 else 8) part("coach_window", -46f + i * 13f, -29f, scale = 1.15f)
        if (cab) {
            part("headlight", 54f, -14f, behind = true)
            // Pantograph.
            strip(0.8f, tone = 1f, light = 0.30f) {
                line(-9f, -41f, -1f, -46f, -8f, -51f)
                line(-14f, -51.4f, -2f, -51.4f)
            }
        }
        for (x in floatArrayOf(-40f, -28f, 28f, 40f)) part("bogie", x, -5f, Motion.SPIN, scale = 0.7f)
    }

    private fun paraglider() =
        cutout("paraglider", Ink.ACCENT_1, Ink.WALL, lift = 0.4f) {
            strip(0.25f, tone = 0.2f, light = 0.30f) {
                for (i in -4..4) line(i * 9.4f, -58f + i * i * 0.9f, i * 0.5f, -6f)
            }
            sheet(light = 0.53f, foot = 0.45f) {
                moveTo(-44f, -44f)
                cubicTo(-34f, -72f, 34f, -72f, 44f, -44f)
                cubicTo(28f, -60f, -28f, -60f, -44f, -44f)
                close()
            }
            print(tone = 0.9f, light = 0.50f) {
                moveTo(-16f, -64.2f)
                quadTo(0f, -66.4f, 16f, -64.2f)
                lineTo(13f, -55.4f)
                quadTo(0f, -57f, -13f, -55.4f)
                close()
            }
            for (i in -5..5) strip(0.3f, tone = 0f, light = 0.36f) { line(i * 7f, -64.6f + i * i * 0.42f, i * 6.4f, -55.8f + i * i * 0.36f) }
            part("pilot", 0f, -3f)
        }

    private fun cow(): List<Cutout> {
        fun leg(
            x: Float,
            phase: Float,
        ) = Part("cow_leg", x, -13f, Motion.SWING, true, 1f, 0.22f, phase, 0f, null, null)
        return listOf(
            cutout("pilot", Ink.DARK, Ink.SKIN, lift = 0.1f) {
                print(tone = 0f, light = 0.5f) { blob(-2.4f, -4f, 2f, -4.4f, 3f, 1f, 8f, 1.6f, 9f, 4f, 0f, 5f, -3f, 2f) }
                print(tone = 0.1f, light = 0.62f) { disc(0f, -6.4f, 2.1f) }
            },
            cutout("cow", Ink.TRUNK, Ink.WALL, lift = 0.25f) {
                for (part in listOf(leg(-13f, 0.5f), leg(8f, 0.25f), leg(-10.6f, 0f), leg(10.6f, 0.75f))) {
                    part(part.art, part.x, part.y, part.motion, part.behind, part.scale, part.swing, part.phase)
                }
                strip(0.9f, tone = 0f, light = 0.42f) { line(-16.4f, -26f, -18f, -20f, -17.4f, -11f) }
                sheet(light = 0.54f, foot = 0.43f, crisp = false) {
                    blob(
                        -17f,
                        -26f,
                        -8f,
                        -27.6f,
                        4f,
                        -27f,
                        11f,
                        -29f,
                        15f,
                        -33f,
                        19f,
                        -33.4f,
                        21f,
                        -30f,
                        26f,
                        -25.4f,
                        25.4f,
                        -22.8f,
                        20f,
                        -23.4f,
                        16.4f,
                        -20f,
                        13f,
                        -13f,
                        4f,
                        -11f,
                        -8f,
                        -10.6f,
                        -15f,
                        -13f,
                    )
                }
                // Simmental markings.
                print(tone = 0.95f, light = 0.51f, foot = 0.47f) {
                    blob(-13f, -26.6f, -5f, -27f, -3f, -21f, -8f, -16f, -13f, -19f)
                    blob(2f, -26.6f, 8f, -27f, 9f, -20f, 5f, -13f, 1f, -18f)
                    blob(17f, -32.4f, 20f, -31f, 25f, -25f, 24f, -23.4f, 19f, -26f)
                }
                strip(0.8f, tone = 0.8f, light = 0.45f) { line(15.4f, -33f, 13.6f, -36f) }
                print(tone = 0f, light = 0.30f) { polygon(14f, -31.6f, 10.4f, -31f, 14f, -29.4f) }
                print(tone = 1f, light = 0.40f) { polygon(14f, -20f, 17f, -20f, 17.6f, -16.4f, 13.4f, -16.4f) }
            },
            cutout("cow_leg", Ink.TRUNK, Ink.WALL, lift = 0.1f) {
                sheet(light = 0.46f, crisp = false) { polygon(-2.2f, -2f, 2.2f, -2f, 1.3f, 6f, 1.5f, 13f, -1.3f, 13f, -1.1f, 6f) }
                print(tone = 0.8f, light = 0.48f) { polygon(-1.1f, 6.6f, 1.3f, 6.6f, 1.4f, 11.6f, -1.2f, 11.6f) }
            },
        )
    }
}
