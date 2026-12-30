package app.foldscape.themes.art

import android.graphics.Path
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

/** What hangs from the upper edge of the screen for Eid. Every piece hangs from its origin. */
internal object FestivalArt {
    val all: List<Cutout> =
        listOf(
            cutout("festoon_cord", Ink.DARK, Ink.ACCENT_2, lift = 0.2f) {
                strip(1.1f, tone = 0.25f) { line(0f, 0f, 0f, 100f) }
            },
            halo("festoon_glow", 62f),
            fanous(),
            fanousPanes(),
            globe(),
            globePanes(),
            crescent(),
            crescentInlay(),
            star(),
            starInlay(),
        )

    /** The tall pierced lantern of Cairo: an onion dome, a glazed body and a tassel. */
    private fun fanous() =
        cutout("festoon_fanous", Ink.ACCENT_2, Ink.WOOD, lift = 0.5f) {
            strip(1.3f, tone = 0.5f) { addCircle(0f, 3.4f, 3.2f, Path.Direction.CW) }
            sheet(light = 0.49f, foot = 0.44f, crisp = false) { dome(top = 6f, base = 31f, half = 14f) }
            for (rib in floatArrayOf(-0.5f, 0f, 0.5f)) {
                strip(0.55f, tone = 0.85f) {
                    moveTo(0f, 10f)
                    quadTo(rib * 32f, 20f, rib * 26f, 31f)
                }
            }
            // The frame is wider at its shoulders than at its feet.
            sheet(light = 0.46f, foot = 0.42f, lift = 0.6f, crisp = false) { polygon(-18f, 35f, 18f, 35f, 13f, 78f, -13f, 78f) }
            part("festoon_fanous_panes", 0f, 0f)
            sheet(light = 0.50f, foot = 0.44f, lift = 0.5f) { box(-19.5f, 30.5f, 19.5f, 35.5f, 1.4f) }
            sheet(light = 0.50f, foot = 0.44f, lift = 0.5f) { box(-14.6f, 77f, 14.6f, 81f, 1.4f) }
            sheet(tone = 0.25f, light = 0.44f, foot = 0.38f, crisp = false) { blob(-11f, 81f, 11f, 81f, 6f, 89f, 0f, 93f, -6f, 89f) }
            tassel(93f)
        }

    /** Three panes of coloured glass behind fretwork, lit from within after dark. */
    private fun fanousPanes() =
        cutout("festoon_fanous_panes", Ink.GLASS, Ink.WOOD, lift = 0f) {
            print(tone = 0f, light = 0.53f, foot = 0.46f) { polygon(-6.6f, 38f, 6.6f, 38f, 5f, 75f, -5f, 75f) }
            print(tone = 0.12f, light = 0.47f, foot = 0.42f) { polygon(-15.8f, 38f, -8.4f, 38f, -6.4f, 75f, -11.6f, 75f) }
            print(tone = 0.12f, light = 0.45f, foot = 0.40f) { polygon(8.4f, 38f, 15.8f, 38f, 11.6f, 75f, 6.4f, 75f) }
            // A pointed arch and a lattice of rhombs on the middle pane, plain bars at the sides.
            strip(0.7f) {
                for (i in 0..3) {
                    val y = 45f + i * 7f
                    val half = 5.9f - i * 0.4f
                    line(-half, y, 0f, y - 4.4f, half, y)
                    line(-half, y, 0f, y + 4.4f, half, y)
                }
            }
            strip(0.6f, tone = 0.8f) {
                for (y in floatArrayOf(47f, 57f, 67f)) {
                    val lean = (y - 38f) / 37f
                    line(-15.8f + 4.2f * lean, y, -8.4f + 2f * lean, y)
                    line(8.4f - 2f * lean, y, 15.8f - 4.2f * lean, y)
                }
            }
            part("festoon_glow", 0f, 57f)
        }

    /** A smaller, rounder lantern of blue glass in a brass cage. */
    private fun globe() =
        cutout("festoon_globe", Ink.ACCENT_3, Ink.ACCENT_2, lift = 0.5f) {
            strip(1.2f) { addCircle(0f, 3f, 2.9f, Path.Direction.CW) }
            sheet(tone = 1f, light = 0.49f, foot = 0.44f, crisp = false) { dome(top = 5f, base = 19f, half = 8.4f) }
            sheet(light = 0.50f, foot = 0.42f, crisp = false) { globeOutline(1f) }
            part("festoon_globe_panes", 0f, 0f)
            sheet(tone = 1f, light = 0.50f, foot = 0.45f, lift = 0.4f) { box(-10f, 18f, 10f, 21.6f, 1.2f) }
            sheet(tone = 1f, light = 0.48f, foot = 0.40f, lift = 0.4f) { box(-7.4f, 58.6f, 7.4f, 62f, 1.2f) }
            tassel(62f)
        }

    private fun globePanes() =
        cutout("festoon_globe_panes", Ink.GLASS, Ink.ACCENT_2, lift = 0f) {
            for (side in floatArrayOf(-1f, 0f, 1f)) {
                print(tone = 0f, light = if (side == 0f) 0.53f else 0.46f) {
                    val x = side * 10.6f
                    val half = if (side == 0f) 4.4f else 3.1f
                    val top = if (side == 0f) 26f else 29.5f
                    // Pointed at both ends, like the windows of a mosque.
                    blob(x, top, x + half, top + 8f, x + half, 47f, x, 54.5f, x - half, 47f, x - half, top + 8f)
                }
            }
            strip(0.8f) {
                line(-15.4f, 40f, 15.4f, 40f)
                line(-5.7f, 23f, -5.7f, 57f)
                line(5.7f, 23f, 5.7f, 57f)
            }
            part("festoon_glow", 0f, 40f, scale = 0.8f)
        }

    /** A slender moon that holds a small star. */
    private fun crescent() =
        cutout("festoon_crescent", Ink.ACCENT_2, Ink.WOOD, lift = 0.5f) {
            strip(0.6f, tone = 0.5f) { line(8f, 0f, 3f, 28f) }
            sheet(light = 0.51f, foot = 0.45f, crisp = false) {
                disc(0f, 23f, 20f)
                punch { disc(7.6f, 19.6f, 16.4f) }
            }
            part("festoon_crescent_inlay", 0f, 0f)
            sheet(light = 0.52f, foot = 0.47f, lift = 0.5f, crisp = false) { star(5, 6.4f, 2.7f, 3.6f, 27f) }
        }

    /** Coloured glass let into the metal. */
    private fun crescentInlay() =
        cutout("festoon_crescent_inlay", Ink.GLASS, Ink.WOOD, lift = 0f) {
            print(tone = 0f) {
                disc(-0.4f, 23.4f, 17.6f)
                punch { disc(5.6f, 20.6f, 17.4f) }
            }
            part("festoon_glow", -8f, 27f, scale = 0.55f)
        }

    /** Two squares turned against each other: the eight-pointed star of Islamic tilework. */
    private fun star() =
        cutout("festoon_star", Ink.ACCENT_1, Ink.ACCENT_2, lift = 0.45f) {
            sheet(light = 0.50f, foot = 0.44f, crisp = false) { star(8, 14f, 10.4f, 0f, 13f) }
            print(tone = 1f, light = 0.50f) {
                star(8, 10.6f, 7.9f, 0f, 13f)
                punch { star(8, 9.0f, 6.7f, 0f, 13f) }
            }
            part("festoon_star_inlay", 0f, 13f)
        }

    private fun starInlay() =
        cutout("festoon_star_inlay", Ink.GLASS, Ink.ACCENT_2, lift = 0f) {
            print(tone = 0f) { star(8, 6.2f, 3.6f) }
            part("festoon_glow", 0f, 0f, scale = 0.4f)
        }

    private fun CutoutBuilder.tassel(top: Float) {
        strip(0.9f, tone = 0.6f) { line(0f, top - 1f, 0f, top + 5f) }
        sheet(tone = 0.7f, light = 0.46f, lift = 0.3f, crisp = false) { disc(0f, top + 6f, 2f) }
        strip(0.6f, tone = 0.75f) {
            for (thread in -3..3) line(thread * 0.42f, top + 7f, thread * 0.95f, top + 20f - thread * thread * 0.22f)
        }
    }

    /** An onion dome from its tip down to its base. */
    private fun Path.dome(
        top: Float,
        base: Float,
        half: Float,
    ) {
        val height = base - top
        moveTo(0f, top)
        cubicTo(half * 0.12f, top + height * 0.30f, half * 1.12f, top + height * 0.36f, half * 1.10f, top + height * 0.70f)
        quadTo(half * 1.06f, top + height * 0.90f, half * 0.86f, base)
        lineTo(-half * 0.86f, base)
        quadTo(-half * 1.06f, top + height * 0.90f, -half * 1.10f, top + height * 0.70f)
        cubicTo(-half * 1.12f, top + height * 0.36f, -half * 0.12f, top + height * 0.30f, 0f, top)
        close()
    }

    private fun Path.globeOutline(scale: Float) =
        blob(
            -8f * scale,
            21f,
            8f * scale,
            21f,
            15f * scale,
            30f,
            16.4f * scale,
            40f,
            13f * scale,
            51f,
            6.4f * scale,
            59.4f,
            -6.4f * scale,
            59.4f,
            -13f * scale,
            51f,
            -16.4f * scale,
            40f,
            -15f * scale,
            30f,
        )
}
