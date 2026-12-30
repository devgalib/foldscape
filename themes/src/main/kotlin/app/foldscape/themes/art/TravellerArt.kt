package app.foldscape.themes.art

import android.graphics.Path
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.art.Cutout
import app.foldscape.engine.paper.art.CutoutBuilder
import app.foldscape.engine.paper.art.Motion
import app.foldscape.engine.paper.art.blob
import app.foldscape.engine.paper.art.box
import app.foldscape.engine.paper.art.cone
import app.foldscape.engine.paper.art.cutout
import app.foldscape.engine.paper.art.disc
import app.foldscape.engine.paper.art.halo
import app.foldscape.engine.paper.art.line
import app.foldscape.engine.paper.art.polygon
import app.foldscape.engine.paper.art.puff

/** Vehicles, boats and balloons, in side view and to scale. All face right, on y = 0. */
internal object TravellerArt {
    private fun CutoutBuilder.wheels(
        rear: Float,
        front: Float,
        scale: Float = 1f,
    ) {
        // Dark arches first, so that wheels sit inside the body.
        for (x in floatArrayOf(rear, front)) print(tone = 0f, light = 0.10f) { disc(x, -7.4f, 8.9f * scale) }
        part("wheel", rear, -7.2f, Motion.SPIN, scale = scale)
        part("wheel", front, -7.2f, Motion.SPIN, scale = scale)
    }

    private fun CutoutBuilder.lamps(
        front: Float,
        rear: Float,
        height: Float,
    ) {
        print(tone = 1f, light = 0.55f) { box(front - 5f, height - 1.2f, front, height + 1.6f, 1f) }
        part("headlight", front, height, behind = true)
        part("tail_glow", rear, height)
    }

    private fun roadVehicles() =
        listOf(
            cone("headlight", 130f, 20f),
            halo("tail_glow", 7f, Ink.EMBER),
            cutout("wheel", Ink.TINT, Ink.CLOUD_SHADE, lift = 0.15f) {
                print(tone = 0f, light = 0.42f) { disc(0f, 0f, 7.4f) }
                print(tone = 0.62f, light = 0.46f) { disc(0f, 0f, 4.7f) }
                for (i in 0 until 5) {
                    print(tone = 0.15f, light = 0.42f) {
                        disc(3.1f * kotlin.math.cos(i * 1.2566f), 3.1f * kotlin.math.sin(i * 1.2566f), 1.05f)
                    }
                }
            },
            cutout("sedan", Ink.ACCENT_1, Ink.CLOUD, lift = 0.4f) {
                sheet(light = 0.53f, foot = 0.40f) {
                    moveTo(-55f, -7f)
                    cubicTo(-57f, -13f, -56f, -20f, -53f, -22.5f)
                    cubicTo(-46f, -24.5f, -38f, -25f, -33f, -26f)
                    cubicTo(-24f, -35f, -14f, -37.4f, -2f, -37.4f)
                    cubicTo(10f, -37.4f, 18f, -32f, 27f, -25.4f)
                    cubicTo(40f, -24f, 50f, -21.5f, 54f, -17f)
                    cubicTo(56f, -13f, 56f, -9f, 55f, -6.4f)
                    close()
                }
                part("sedan_glass", 0f, 0f)
                strip(0.45f, tone = 0f, light = 0.30f) {
                    line(-1f, -25f, -2f, -6.6f)
                    line(-25f, -24f, -22f, -14f)
                    line(23f, -24f, 21f, -8f)
                }
                print(tone = 0.25f, light = 0.56f) { polygon(-54f, -20.6f, 26f, -21.6f, 50f, -19f, 26f, -20.7f) }
                print(tone = 0f, light = 0.30f) { polygon(-55f, -8.6f, 55f, -8.6f, 54f, -5.6f, -54f, -5.6f) }
                wheels(-34f, 35f)
                lamps(front = 54.6f, rear = -54.6f, height = -17f)
            },
            cutout("sedan_glass", Ink.TINT, Ink.CLOUD_SHADE, lift = 0.1f) {
                print(tone = 0.1f, light = 0.52f, foot = 0.44f) {
                    polygon(-28f, -26f, -20f, -32.6f, -12f, -35f, -3f, -35.4f, -2.2f, -25.6f)
                    polygon(0f, -25.6f, -0.8f, -35.4f, 8f, -34.4f, 15f, -30.6f, 22f, -25.4f)
                }
                print(tone = 0.55f, light = 0.50f) { polygon(-16f, -34f, -12f, -35f, -18f, -26f, -22.6f, -26f) }
            },
            cutout("estate", Ink.ACCENT_3, Ink.CLOUD, lift = 0.4f) {
                sheet(light = 0.53f, foot = 0.40f) {
                    moveTo(-54f, -7f)
                    cubicTo(-56f, -16f, -55f, -25f, -51f, -29f)
                    cubicTo(-47f, -36f, -42f, -39f, -34f, -39.4f)
                    lineTo(4f, -39.4f)
                    cubicTo(14f, -39f, 21f, -33f, 29f, -27f)
                    cubicTo(42f, -25.4f, 50f, -22.4f, 53f, -18f)
                    cubicTo(55f, -13f, 55f, -9f, 54f, -6.4f)
                    close()
                }
                strip(0.9f, tone = 0.5f, light = 0.44f) { line(-38f, -41.2f, -2f, -41.2f) }
                part("estate_glass", 0f, 0f)
                strip(0.45f, tone = 0f, light = 0.30f) {
                    line(1f, -27f, 0f, -6.6f)
                    line(-24f, -27f, -23f, -13f)
                    line(25f, -26f, 23f, -8f)
                }
                print(tone = 0f, light = 0.30f) { polygon(-54f, -9f, 54f, -9f, 53f, -5.6f, -53f, -5.6f) }
                wheels(-33f, 34f)
                lamps(front = 53.4f, rear = -53.4f, height = -18f)
            },
            cutout("estate_glass", Ink.TINT, Ink.CLOUD_SHADE, lift = 0.1f) {
                print(tone = 0.1f, light = 0.52f, foot = 0.44f) {
                    polygon(-48f, -28f, -44f, -35.4f, -38f, -37f, -26f, -37f, -26f, -27.6f)
                    polygon(-24f, -27.6f, -24f, -37f, 0f, -37f, 0.4f, -27.4f)
                    polygon(2.6f, -27.4f, 2.2f, -37f, 6f, -36.6f, 14f, -32.6f, 22f, -27f)
                }
            },
            cutout("van", Ink.CLOUD_SHADE, Ink.CLOUD, lift = 0.4f) {
                sheet(light = 0.51f, foot = 0.41f) {
                    moveTo(-58f, -7f)
                    lineTo(-58f, -50f)
                    cubicTo(-57f, -53f, -55f, -54f, -52f, -54f)
                    lineTo(18f, -54f)
                    cubicTo(28f, -53f, 34f, -42f, 40f, -32f)
                    cubicTo(50f, -30f, 56f, -26f, 57.6f, -20f)
                    lineTo(57.6f, -6.4f)
                    close()
                }
                part("van_glass", 0f, 0f)
                strip(0.45f, tone = 0f, light = 0.34f) {
                    line(6f, -52f, 6f, -7f)
                    line(-24f, -52f, -24f, -7f)
                    line(34f, -32f, 32f, -8f)
                }
                print(tone = 0f, light = 0.26f) { polygon(-58f, -9f, 57.6f, -9f, 57f, -5.6f, -57f, -5.6f) }
                wheels(-37f, 38f)
                lamps(front = 57.4f, rear = -57.4f, height = -20f)
            },
            cutout("van_glass", Ink.TINT, Ink.CLOUD_SHADE, lift = 0.1f) {
                print(tone = 0.1f, light = 0.52f, foot = 0.44f) { polygon(10f, -33f, 10f, -49f, 18f, -49f, 26f, -44f, 32.6f, -32.6f) }
            },
        )

    private fun railway() =
        listOf(
            cutout("bogie", Ink.TINT, Ink.CLOUD_SHADE, lift = 0.1f) {
                print(tone = 0f, light = 0.40f) { disc(0f, 0f, 6.4f) }
                print(tone = 0.4f, light = 0.44f) { disc(0f, 0f, 4.6f) }
                print(tone = 0f, light = 0.40f) {
                    box(-0.6f, -4.6f, 0.6f, 4.6f)
                    box(-4.6f, -0.6f, 4.6f, 0.6f)
                }
            },
            cutout("locomotive", Ink.PINE, Ink.TINT, lift = 0.4f) {
                sheet(tone = 1f, light = 0.44f, crisp = false) { polygon(-46f, -13f, 47f, -13f, 56f, -2.4f, 45f, -5f, -46f, -6f) }
                sheet(tone = 0.05f, light = 0.54f, foot = 0.36f) { box(-16f, -31f, 45f, -12f, 4f) }
                for (x in floatArrayOf(-4f, 12f, 28f)) print(tone = 0.4f, light = 0.50f) { box(x, -31f, x + 1.2f, -12f) }
                sheet(tone = 1f, light = 0.45f, foot = 0.38f, lift = 0.3f, crisp = false) {
                    polygon(33f, -30f, 32f, -43f, 31f, -45f, 41f, -45f, 40f, -43f, 39f, -30f)
                }
                sheet(tone = 0.7f, light = 0.46f, lift = 0.3f, crisp = false) { box(14f, -37f, 21f, -30f, 3f) }
                sheet(tone = 0.8f, light = 0.42f, lift = 0.3f, crisp = false) { box(41f, -29f, 47f, -13f, 2f) }
                sheet(light = 0.50f, foot = 0.40f) { polygon(-45f, -9f, -45f, -41f, -15f, -41f, -15f, -9f) }
                sheet(tone = 1f, light = 0.44f, lift = 0.4f) { polygon(-49f, -41f, -44f, -45f, -16f, -45f, -11f, -41f) }
                part("cab_window", -35f, -31f)
                part("cab_window", -24f, -31f)
                for (x in floatArrayOf(-34f, -12f)) part("bogie", x, -6.6f, Motion.SPIN)
                part("bogie", 7f, -6.6f, Motion.SPIN)
                for (x in floatArrayOf(25f, 38f)) part("bogie", x, -5f, Motion.SPIN, scale = 0.72f)
                strip(1.2f, tone = 0.7f, light = 0.54f) { line(-34f, -5f, 7f, -5f) }
                part("headlight", 46f, -25f, behind = true)
            },
            cutout("cab_window", Ink.GLASS, Ink.WALL, lift = 0.05f) {
                print(tone = 0f) { box(-3.6f, -4.6f, 3.6f, 4.6f, 0.8f) }
                part("glow_small", 0f, 0f, scale = 0.8f)
            },
            cutout("carriage", Ink.ACCENT_1, Ink.WALL, lift = 0.4f) {
                print(tone = 0f, light = 0.08f) { box(-50f, -10f, 50f, -5f) }
                sheet(light = 0.51f, foot = 0.41f) { box(-55f, -38f, 55f, -8f, 1.5f) }
                print(tone = 0.72f, light = 0.49f) { box(-55f, -33f, 55f, -19f) }
                sheet(tone = 0f, light = 0.20f, lift = 0.3f, crisp = false) { polygon(-56f, -37f, -52f, -41.6f, 52f, -41.6f, 56f, -37f) }
                for (i in 0 until 9) part("coach_window", -44f + i * 11f, -26f)
                for (x in floatArrayOf(-42f, -30f, 30f, 42f)) part("bogie", x, -5f, Motion.SPIN, scale = 0.74f)
            },
            cutout("coach_window", Ink.GLASS, Ink.DARK, lift = 0.05f) {
                print(tone = 0f) { box(-3.6f, -4.4f, 3.6f, 4.4f, 0.9f) }
            },
            puff("smoke", 24f, Ink.CLOUD),
        )

    private fun boats() =
        listOf(
            cutout("sloop", Ink.WALL, Ink.WOOD, lift = 0.4f) {
                strip(0.9f, tone = 1f, light = 0.42f) { line(1f, -6f, 1f, -104f) }
                strip(0.9f, tone = 1f, light = 0.42f) { line(1f, -13f, -31f, -14.6f) }
                sheet(light = 0.52f, foot = 0.42f) {
                    moveTo(-34f, -8f)
                    cubicTo(-12f, -6f, 16f, -6.4f, 40f, -10.4f)
                    cubicTo(34f, -3f, 27f, 3f, 20f, 5f)
                    lineTo(-25f, 5f)
                    cubicTo(-30f, 2f, -33f, -3f, -34f, -8f)
                    close()
                }
                print(tone = 0.9f, light = 0.44f) { polygon(-33f, -5.4f, 36f, -7.4f, 35f, -6f, -32f, -4f) }
                part("mainsail", 0f, -15f)
                part("genoa", 2.6f, -9f)
                part("glow_small", -8f, -9f)
            },
            cutout("mainsail", Ink.WALL, Ink.CLOUD_SHADE, lift = 0.35f) {
                sheet(tone = 0.1f, light = 0.53f, foot = 0.49f, crisp = false) {
                    moveTo(0f, 0f)
                    lineTo(0f, -87f)
                    cubicTo(-13f, -58f, -25f, -28f, -31f, 0.6f)
                    close()
                }
                seams(-1f, 31f, 87f)
            },
            cutout("genoa", Ink.WALL, Ink.CLOUD_SHADE, lift = 0.35f) {
                sheet(tone = 0.35f, light = 0.50f, foot = 0.46f, crisp = false) {
                    moveTo(0f, -86f)
                    cubicTo(4f, -54f, 3f, -26f, -3f, -5f)
                    lineTo(36f, -1.6f)
                    close()
                }
                seams(1f, 30f, 82f)
            },
            cutout("trawler", Ink.ACCENT_3, Ink.WALL, lift = 0.4f) {
                strip(0.8f, tone = 0.5f, light = 0.36f) {
                    line(-10f, -12f, -10f, -56f)
                    line(-10f, -54f, -38f, -16f)
                    line(-10f, -54f, 38f, -20f)
                }
                sheet(tone = 0.95f, light = 0.49f, foot = 0.44f, crisp = false) { polygon(-2f, -12f, -1f, -35f, 17f, -35f, 20f, -13f) }
                sheet(tone = 0.4f, light = 0.42f, lift = 0.3f) { polygon(-5f, -35f, -3f, -38f, 19f, -38f, 21f, -35f) }
                sheet(light = 0.50f, foot = 0.38f) {
                    moveTo(-42f, -13f)
                    cubicTo(-14f, -10f, 18f, -12f, 46f, -22f)
                    cubicTo(42f, -9f, 36f, 1f, 30f, 5f)
                    lineTo(-34f, 5f)
                    close()
                }
                strip(0.8f, tone = 0.8f) { line(-41f, -10.4f, -10f, -8f, 18f, -9.6f, 44f, -18f) }
                part("cab_window", 4f, -27f, scale = 0.7f)
                part("cab_window", 12f, -27f, scale = 0.7f)
                part("glow_small", -10f, -56f)
            },
        )

    private fun CutoutBuilder.seams(
        side: Float,
        width: Float,
        height: Float,
    ) {
        for (i in 1..4) {
            val y = -height * i / 5f
            strip(0.35f, tone = 0.8f, light = 0.44f) { line(0f, y, side * width * (1f - i / 5f) * 0.86f, y + 3f) }
        }
    }

    private fun balloons(): List<Cutout> {
        fun balloon(
            id: String,
            detail: Ink,
        ) = cutout(id, Ink.ACCENT_1, detail, lift = 0.6f) {
            strip(0.5f, tone = 0f, light = 0.30f) {
                line(-9f, -25f, -4.4f, -2f)
                line(9f, -25f, 4.4f, -2f)
                line(-3f, -23f, -2f, -2f)
                line(3f, -23f, 2f, -2f)
            }
            sheet(light = 0.52f, foot = 0.42f, crisp = false) { envelope(1f) }
            // Narrowing gores wrap the envelope and give it a round body.
            for ((index, k) in floatArrayOf(0.92f, 0.76f, 0.54f, 0.28f).withIndex()) {
                print(
                    tone =
                        if (index % 2 ==
                            0
                        ) {
                            0.82f
                        } else {
                            0f
                        },
                    light = 0.45f + index * 0.022f,
                    foot = 0.41f + index * 0.02f,
                ) { envelope(k) }
            }
            print(tone = 0f, light = 0.36f, foot = 0.34f) {
                envelope(1f)
                op(
                    Path().apply { blob(-9f, -124f, 22f, -112f, 27f, -78f, 14f, -40f, 2f, -20f, -60f, -20f, -60f, -124f) },
                    Path.Op.DIFFERENCE,
                )
            }
            part("basket", 0f, 0f)
            part("glow_large", 0f, -48f)
        }
        return listOf(
            balloon("balloon_a", Ink.WALL),
            balloon("balloon_b", Ink.ACCENT_2),
            cutout("basket", Ink.WOOD, Ink.DARK, lift = 0.2f) {
                sheet(light = 0.48f, foot = 0.38f, crisp = false) { polygon(-5f, -2f, 5f, -2f, 4.4f, 7f, -4.4f, 7f) }
                strip(1f, tone = 0.3f) { line(-5.2f, -2f, 5.2f, -2f) }
            },
        )
    }

    private fun Path.envelope(width: Float) {
        moveTo(0f, -122f)
        cubicTo(27f * width, -122f, 42f * width, -102f, 42f * width, -80f)
        cubicTo(42f * width, -56f, 20f * width, -40f, 8f * width, -24f)
        lineTo(-8f * width, -24f)
        cubicTo(-20f * width, -40f, -42f * width, -56f, -42f * width, -80f)
        cubicTo(-42f * width, -102f, -27f * width, -122f, 0f, -122f)
        close()
    }

    val all: List<Cutout> = roadVehicles() + railway() + boats() + balloons()
}
