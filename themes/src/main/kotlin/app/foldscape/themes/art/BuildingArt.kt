package app.foldscape.themes.art

import android.graphics.Matrix
import android.graphics.Path
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.art.Cutout
import app.foldscape.engine.paper.art.CutoutBuilder
import app.foldscape.engine.paper.art.box
import app.foldscape.engine.paper.art.cone
import app.foldscape.engine.paper.art.cutout
import app.foldscape.engine.paper.art.disc
import app.foldscape.engine.paper.art.halo
import app.foldscape.engine.paper.art.line
import app.foldscape.engine.paper.art.polygon

/**
 * Buildings and structures.
 *
 * Houses show a lit gable and a shaded long side. That second face, drawn in slight perspective,
 * is what separates architecture from a pictogram.
 */
internal object BuildingArt {
    private fun lights() =
        listOf(
            halo("glow_small", 13f),
            halo("glow_large", 40f),
            cone("beam", 360f, 34f),
            halo("flare", 40f, Ink.BEAM),
        )

    private fun openings() =
        listOf(
            // Tall sash window with a sill.
            cutout("sash", Ink.GLASS, Ink.WALL, lift = 0.1f) {
                print(tone = 0.8f, light = 0.42f) { box(-3.3f, -5.4f, 3.3f, 5.6f) }
                print(tone = 0f, light = 0.51f, foot = 0.47f) { box(-2.6f, -4.7f, 2.6f, 4.6f) }
                strip(0.55f, tone = 0.8f) {
                    line(0f, -4.7f, 0f, 4.6f)
                    line(-2.6f, 0f, 2.6f, 0f)
                }
                part("glow_small", 0f, 0f)
            },
            cutout("arched", Ink.GLASS, Ink.DARK, lift = 0.1f) {
                print(tone = 0.7f, light = 0.45f) { box(-2.6f, -5.6f, 2.6f, 4.6f, 2.6f) }
                print(tone = 0f) { box(-1.8f, -4.8f, 1.8f, 4.2f, 1.8f) }
                part("glow_small", 0f, 0f, scale = 0.8f)
            },
        )

    private fun house(
        id: String,
        roof: Ink,
        long: Float,
    ) = listOf(
        cutout(id, Ink.WALL, Ink.WOOD, lift = 0.5f) {
            // Shaded long side, then the lit gable.
            sheet(light = 0.41f, foot = 0.37f, crisp = false) { polygon(-6f, 6f, -6f, -27f, long, -25f, long, 5f) }
            sheet(light = 0.53f, foot = 0.49f, lift = 0.3f, crisp = false) { polygon(-36f, 6f, -36f, -27f, -21f, -47f, -6f, -27f, -6f, 6f) }
            print(tone = 0.35f, light = 0.40f) { polygon(-36f, 6f, -36f, 2.4f, -6f, 2.4f, long, 1.8f, long, 5f, -6f, 6f) }
            sheet(tone = 0.75f, light = 0.40f, lift = 0.3f, crisp = false) { box(-24.6f, -14f, -17.4f, 5f) }
            print(tone = 0.4f, light = 0.40f) { disc(-21f, -36f, 1.7f) }
            part("$id-roof", 0f, 0f)
            part("sash", -30.6f, -15f, scale = 0.72f)
            part("sash", -11.4f, -15f, scale = 0.72f)
            val windows = ((long + 2f) / 15f).toInt()
            for (i in 0 until windows) part("sash", 3f + i * 14.5f, -14f, scale = 0.72f)
        },
        cutout("$id-roof", roof, Ink.WALL, lift = 0.35f) {
            sheet(tone = 0.55f, light = 0.40f, crisp = false) { box(long - 15f, -57f, long - 9f, -40f) }
            print(tone = 0f, light = 0.40f) { box(long - 16f, -58f, long - 8f, -55.6f) }
            sheet(light = 0.49f, foot = 0.42f) { polygon(-21.6f, -50f, long - 14f, -48f, long + 4f, -23f, -4f, -24.4f) }
            // Courses of slate, barely visible.
            for (i in 1..4) {
                val t = i / 5f
                strip(0.4f, tone = 0f, light = 0.37f) { line(-21.6f + 17.6f * t, -50f + 25.6f * t, long - 14f + 18f * t, -48f + 25f * t) }
            }
            sheet(
                light = 0.53f,
                lift = 0.4f,
                crisp = false,
            ) { polygon(-21.4f, -51f, -39.6f, -26.4f, -37.4f, -24f, -21f, -46f, -5f, -24f, -3f, -25f) }
        },
    )

    private fun windmill() =
        listOf(
            cutout("windmill", Ink.WALL, Ink.ROOF, lift = 0.6f) {
                sheet(light = 0.52f, foot = 0.48f, crisp = false) { polygon(-25f, 8f, -13.4f, -96f, 13.4f, -96f, 25f, 8f) }
                print(tone = 0f, light = 0.46f, foot = 0.43f) { polygon(-6f, 8f, -3.4f, -96f, 5.6f, -96f, 10f, 8f) }
                print(tone = 0f, light = 0.39f, foot = 0.36f) { polygon(10f, 8f, 5.6f, -96f, 13.4f, -96f, 25f, 8f) }
                for (i in 1..9) {
                    val y = 8f - i * 10.4f
                    val half = 25f - i * 1.16f
                    strip(0.35f, tone = 0f, light = 0.40f) { line(-half, y, half, y) }
                }
                sheet(tone = 0.8f, light = 0.40f, lift = 0.3f, crisp = false) { box(-3f, -12f, 5f, 8f, 1f) }
                // Gallery with a thin railing.
                sheet(tone = 0.6f, light = 0.40f, lift = 0.6f) { polygon(-27f, -34f, 27f, -34f, 24f, -31f, -24f, -31f) }
                strip(0.6f, tone = 0.7f, light = 0.40f) {
                    line(-27f, -41f, 27f, -41f)
                    for (i in 0..10) line(-27f + i * 5.4f, -41f, -27f + i * 5.4f, -34f)
                }
                sheet(tone = 1f, light = 0.50f, foot = 0.42f, lift = 0.4f) {
                    polygon(-16f, -94f, -13f, -104f, -5f, -113f, 4f, -114f, 12f, -106f, 16f, -94f)
                }
                print(tone = 1f, light = 0.38f) { polygon(5f, -94f, 4f, -114f, 12f, -106f, 16f, -94f) }
                part("arched", 1f, -52f, scale = 0.85f)
                part("arched", 1f, -76f, scale = 0.75f)
            },
            // Lattice sails: a stock, a frame and thin laths, mostly air.
            cutout("sails", Ink.WOOD, Ink.WALL, lift = 0.35f) {
                for (quarter in 0 until 4) {
                    val turn = Matrix().apply { setRotate(quarter * 90f + 12f) }
                    sheet(tone = 0.85f, light = 0.48f, lift = 0.5f, crisp = false) {
                        polygon(1.4f, -17f, 9.6f, -17f, 9.6f, -70f, 1.4f, -70f)
                        transform(turn)
                    }
                    strip(0.45f, tone = 0.1f, light = 0.40f) {
                        for (i in 0..13) line(-2f, -17f - i * 4.08f, 9.6f, -17f - i * 4.08f)
                        line(5.4f, -17f, 5.4f, -70f)
                        line(9.6f, -17f, 9.6f, -70f)
                        transform(turn)
                    }
                    strip(1.5f, tone = 0f, light = 0.40f) {
                        line(0f, 0f, 0f, -72f)
                        transform(turn)
                    }
                }
                sheet(tone = 0f, light = 0.40f, lift = 0.4f) { disc(0f, 0f, 3.2f) }
            },
        )

    private fun lighthouse() =
        listOf(
            cutout("lighthouse", Ink.WALL, Ink.ACCENT_1, lift = 0.7f) {
                sheet(light = 0.53f, foot = 0.50f, crisp = false) { tower(-1f, 1f) }
                print(tone = 0f, light = 0.47f, foot = 0.44f) { tower(-0.28f, 1f) }
                print(tone = 0f, light = 0.40f, foot = 0.37f) { tower(0.42f, 1f) }
                // One restrained band of colour, shaded with the faces.
                print(tone = 0.92f, light = 0.50f) { band(-1f, 1f) }
                print(tone = 0.92f, light = 0.44f) { band(-0.28f, 1f) }
                print(tone = 0.92f, light = 0.37f) { band(0.42f, 1f) }
                sheet(tone = 0.15f, light = 0.45f, lift = 0.6f) { polygon(-15f, -166f, -19f, -173f, 19f, -173f, 15f, -166f) }
                strip(0.6f, tone = 0.3f, light = 0.28f) {
                    line(-19f, -181f, 19f, -181f)
                    line(-19f, -177f, 19f, -177f)
                    for (i in 0..9) line(-19f + i * 4.22f, -181f, -19f + i * 4.22f, -173f)
                }
                sheet(tone = 0.7f, light = 0.34f, lift = 0.3f, crisp = false) { box(-3.6f, -11f, 3.6f, 8f, 3f) }
                part("arched", 0f, -44f)
                part("arched", 0f, -86f, scale = 0.9f)
                part("arched", 0f, -128f, scale = 0.8f)
                part("lantern", 0f, -173f)
            },
            cutout("lantern", Ink.GLASS, Ink.DARK, lift = 0.4f) {
                sheet(tone = 0f, light = 0.51f, crisp = false) { box(-9f, -19f, 9f, 0f) }
                strip(0.8f) {
                    for (x in floatArrayOf(-9f, -4.2f, 0f, 4.2f, 9f)) line(x, -19f, x, 0f)
                    line(-9f, -9.5f, 9f, -9.5f)
                }
                part("lantern_cap", 0f, -19f)
            },
            cutout("lantern_cap", Ink.ACCENT_1, Ink.DARK, lift = 0.35f) {
                strip(0.9f) { line(0f, -14f, 0f, -26f) }
                sheet(light = 0.48f, foot = 0.42f) { polygon(-12f, 1f, -7.6f, -8f, 0f, -14f, 7.6f, -8f, 12f, 1f) }
                print(tone = 0f, light = 0.36f) { polygon(3.6f, 1f, 0f, -14f, 7.6f, -8f, 12f, 1f) }
            },
        )

    /** A slice of the tapering tower between two faces, given as fractions of its half width. */
    private fun Path.tower(
        from: Float,
        to: Float,
    ) = polygon(from * 25f, 8f, from * 13.5f, -168f, to * 13.5f, -168f, to * 25f, 8f)

    private fun Path.band(
        from: Float,
        to: Float,
    ) = polygon(from * 18.6f, -90f, from * 16f, -130f, to * 16f, -130f, to * 18.6f, -90f)

    private fun street() =
        listOf(
            cutout("lamp_post", Ink.DARK, Ink.WOOD, lift = 0.25f) {
                strip(1.3f, tone = 0f) { line(0f, 5f, 0f, -58f) }
                strip(2.4f, tone = 0f) { line(0f, 5f, 0f, -6f) }
                strip(0.8f, tone = 0f) { line(-4f, -50f, 4f, -50f) }
                print(tone = 0f) { polygon(-4f, -66f, 0f, -70f, 4f, -66f) }
                part("lamp_glass", 0f, -61f)
            },
            cutout("lamp_glass", Ink.GLASS, Ink.DARK, lift = 0.1f) {
                print(tone = 0f) { polygon(-3f, -5f, 3f, -5f, 2f, 4f, -2f, 4f) }
                part("glow_large", 0f, 0f)
            },
            cutout("road_dash", Ink.WALL, lift = 0f) { print(tone = 0f, light = 0.46f) { box(-13f, -0.8f, 13f, 0.8f) } },
            // Slim riverside railing.
            cutout("railing", Ink.DARK, Ink.WALL, lift = 0.25f) {
                strip(1.1f, tone = 0.18f) { line(-51f, -15f, 51f, -15f) }
                strip(0.5f, tone = 0.12f) {
                    line(-51f, -10.6f, 51f, -10.6f)
                    line(-51f, -6.4f, 51f, -6.4f)
                }
                for (x in intArrayOf(-34, 0, 34)) strip(1.3f, tone = 0.12f) { line(x + 0f, 4f, x + 0f, -16f) }
            },
            // Dry-stone wall with a slightly uneven cap.
            cutout("stone_wall", Ink.RANGE_SHADE, Ink.WALL, lift = 0.4f) { stones() },
            cutout("piling", Ink.WOOD, Ink.DARK, lift = 0.35f) {
                sheet(tone = 0.25f, light = 0.46f, foot = 0.36f, crisp = false) { box(-3f, -4f, 3f, 110f) }
            },
            cutout("viaduct", Ink.WALL, Ink.RANGE_SHADE, lift = 0.35f) {
                sheet(tone = 0.34f, light = 0.42f, crisp = false) { arcade(inset = 0f) }
                sheet(tone = 0.24f, light = 0.50f, foot = 0.44f, lift = 0.5f, crisp = false) { arcade(inset = 3.4f) }
                for (row in 1..5) strip(0.35f, tone = 0.4f, light = 0.42f) { line(-202f, row * 3.6f, 202f, row * 3.6f) }
                sheet(tone = 0.12f, light = 0.52f, lift = 0.4f) { box(-203f, -3.4f, 203f, 1.6f) }
            },
        )

    private fun CutoutBuilder.stones() {
        val random =
            app.foldscape.engine.core
                .SeededRandom(6)
        sheet(tone = 0.05f, light = 0.40f, crisp = false) { box(-51f, -11f, 51f, 5f) }
        for (row in 0 until 3) {
            var x = -51f
            while (x < 50f) {
                val width = random.range(4.5f, 9.5f).coerceAtMost(51f - x)
                val shade = random.range(0.43f, 0.54f)
                val top = -11f + row * 4.6f
                print(tone = random.range(0.05f, 0.4f), light = shade) { box(x + 0.4f, top + 0.4f, x + width - 0.4f, top + 4.2f, 1.2f) }
                x += width
            }
        }
        print(tone = 0.35f, light = 0.52f) { box(-51f, -13f, 51f, -11f) }
    }

    /**
     * Tall round arches. A segment is 400 units wide and slightly overlaps its neighbours.
     *
     * @param inset widens the openings, so that the sheet behind shows as the arch's thickness
     */
    private fun Path.arcade(inset: Float) {
        box(-202f, 0f, 202f, 130f)
        for (i in 0 until 6) {
            val center = -166.7f + i * 66.7f
            punch {
                addCircle(center - inset * 0.5f, 48f, 24f + inset * 0.5f, Path.Direction.CW)
                addRect(center - 24f - inset, 48f, center + 24f, 140f, Path.Direction.CW)
            }
        }
    }

    val all: List<Cutout> =
        lights() + openings() + windmill() + lighthouse() + street() +
            house("cottage", Ink.ROOF, long = 26f) +
            house("farmhouse", Ink.RANGE_SHADE, long = 44f)
}
