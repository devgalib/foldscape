package app.foldscape.themes.art

import android.graphics.Path
import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.core.lerp
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.art.Cutout
import app.foldscape.engine.paper.art.cutout
import app.foldscape.engine.paper.art.polygon

/** Mountains, buttes and boulders, eroded from a seed. */
internal object Geology {
    val all: List<Cutout> =
        listOf(
            mountain("peak_a", seed = 4, height = 168f, left = 214f, right = 236f),
            mountain("peak_b", seed = 9, height = 126f, left = 172f, right = 160f),
            mountain("peak_c", seed = 21, height = 146f, left = 158f, right = 204f),
            // Glaciers reach far down on the four-thousanders.
            mountain("glacier_a", seed = 13, height = 210f, left = 230f, right = 250f, snowline = 0.24f),
            mountain("glacier_b", seed = 28, height = 170f, left = 220f, right = 190f, snowline = 0.28f),
            butte("butte_a", seed = 5, height = 164f, top = 74f, base = 128f),
            butte("butte_b", seed = 14, height = 196f, top = 23f, base = 66f),
            butte("butte_c", seed = 31, height = 122f, top = 104f, base = 160f),
            boulder("boulder_a", seed = 3, width = 44f, height = 34f),
            boulder("boulder_b", seed = 12, width = 27f, height = 20f),
        )

    /**
     * A peak with a broken ridge line, spurs that catch or lose the light, and snow in the gullies.
     */
    private fun mountain(
        id: String,
        seed: Int,
        height: Float,
        left: Float,
        right: Float,
        snowline: Float = 0.60f,
    ) = cutout(id, Ink.RANGE, Ink.SNOWCAP, lift = 0.8f) {
        val random = SeededRandom(seed)
        val west = slope(random, -left, height)
        val east = slope(random, right, height)
        val spine = spur(random, 0f, -height, random.range(-12f, 16f), 44f, 11)

        sheet(light = 0.54f, foot = 0.47f, crisp = false) { outline(west, east) }
        print(tone = 0f, light = 0.39f, foot = 0.44f) { outline(spine, east) }
        // Spurs: narrow wedges of shade on the lit face, and of light on the shaded one.
        for (i in 1..5) {
            val a = west[(i * west.size / 7).coerceAtMost(west.lastIndex)]
            wedge(random, lerp(a.first, 0f, random.range(0.15f, 0.7f)), a.second + 8f, -1f, height, 0.43f)
            val b = east[(i * east.size / 7).coerceAtMost(east.lastIndex)]
            wedge(random, lerp(b.first, 0f, random.range(0.15f, 0.6f)), b.second + 10f, 1f, height, 0.48f)
        }
        val line = -height * snowline
        print(tone = 0.95f, light = 0.51f) { snow(random, west, spine, line) }
        print(tone = 0.72f, light = 0.44f) { snow(random, spine, east, line * 1.06f) }
    }

    private fun app.foldscape.engine.paper.art.CutoutBuilder.wedge(
        random: SeededRandom,
        x: Float,
        y: Float,
        side: Float,
        height: Float,
        light: Float,
    ) {
        val length = height * random.range(0.25f, 0.5f)
        val edge = spur(random, x, y, x + side * length * 0.5f, y + length, 5)
        val back = spur(random, x, y, x + side * length * 0.16f, y + length * 0.95f, 5)
        print(tone = 0f, light = light, foot = 0.47f) { outline(edge, back) }
    }

    /** One side of the silhouette, from the summit down. Steeper near the top. */
    private fun slope(
        random: SeededRandom,
        reach: Float,
        height: Float,
    ): List<Pair<Float, Float>> {
        val steps = 22
        return List(steps + 1) { i ->
            val t = i / steps.toFloat()
            val x = reach * (t * 0.62f + t * t * 0.38f)
            val rough = if (i == 0) 0f else random.range(-1f, 1f) * (3f + 6f * t)
            x to -height + (height + 44f) * t + rough
        }
    }

    private fun spur(
        random: SeededRandom,
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        steps: Int,
    ): List<Pair<Float, Float>> =
        List(steps + 1) { i ->
            val t = i / steps.toFloat()
            val wander = if (i == 0) 0f else random.range(-1f, 1f) * 9f * (0.4f + t)
            lerp(x0, x1, t) + wander to lerp(y0, y1, t)
        }

    /** The area between two lines that share their first point. */
    private fun Path.outline(
        one: List<Pair<Float, Float>>,
        other: List<Pair<Float, Float>>,
    ) {
        moveTo(one[0].first, one[0].second)
        for (i in 1..one.lastIndex) lineTo(one[i].first, one[i].second)
        for (i in other.lastIndex downTo 1) lineTo(other[i].first, other[i].second)
        close()
    }

    /** Snow between two lines, ending in fingers of uneven length where it lies in gullies. */
    private fun Path.snow(
        random: SeededRandom,
        one: List<Pair<Float, Float>>,
        other: List<Pair<Float, Float>>,
        line: Float,
    ) {
        val a = one.takeWhile { it.second < line }
        val b = other.takeWhile { it.second < line }
        if (a.size < 2 || b.size < 2) return
        moveTo(a[0].first, a[0].second)
        for (i in 1..a.lastIndex) lineTo(a[i].first, a[i].second)
        // Broad snowfields break up more finely than small caps.
        val fingers = (9 * (a.size + b.size) / 18).coerceIn(9, 27)
        for (i in 1 until fingers) {
            val t = i / fingers.toFloat()
            val x = lerp(a.last().first, b.last().first, t)
            val y = lerp(a.last().second, b.last().second, t)
            lineTo(x, y + if (random.nextFloat() < 0.5f) random.range(3f, 24f) else -random.range(2f, 20f))
        }
        for (i in b.lastIndex downTo 1) lineTo(b[i].first, b[i].second)
        close()
    }

    /** A flat-topped tower of layered sandstone standing on its own scree. */
    private fun butte(
        id: String,
        seed: Int,
        height: Float,
        top: Float,
        base: Float,
    ) = cutout(id, Ink.RANGE, Ink.RANGE_SHADE, lift = 0.8f) {
        val random = SeededRandom(seed)
        val shoulder = -height * 0.42f
        val west = cliff(random, -top, -base, height, shoulder)
        val east = cliff(random, top, base, height, shoulder)
        val edge = List(west.size) { lerp(west[it].first, east[it].first, 0.66f) + random.range(-3f, 3f) to west[it].second }
        sheet(light = 0.54f, foot = 0.48f, crisp = false) { closed(west, east) }
        print(tone = 1f, light = 0.45f, foot = 0.49f) { closed(edge, east) }
        // Weathering splits the wall into columns, each turned slightly differently to the sun.
        val columns = (top / 7f).toInt().coerceIn(4, 12)
        for (i in 0 until columns) {
            val x0 = lerp(-top * 0.98f, top * 0.9f, i / columns.toFloat())
            val x1 = x0 + top * 1.9f / columns * random.range(0.45f, 0.95f)
            val shaded = x0 > top * 0.3f
            val head = -height * random.range(0.80f, 0.95f)
            val toe = shoulder * random.range(0.55f, 1.12f)
            val lit = (if (shaded) 0.43f else 0.50f) + random.range(-0.025f, 0.035f)
            print(tone = if (shaded) 0.85f else 0.12f, light = lit, foot = lit - 0.02f) {
                polygon(
                    x0,
                    head,
                    lerp(x0, x1, 0.5f),
                    head - random.range(1f, 5f),
                    x1,
                    head + random.range(0f, 7f),
                    x1 - random.range(0f, 2f),
                    lerp(head, toe, 0.5f),
                    x1 + random.range(-2f, 2f),
                    toe,
                    lerp(x0, x1, 0.4f),
                    toe + random.range(4f, 12f),
                    x0 + random.range(-1f, 1.5f),
                    toe - random.range(0f, 6f),
                )
            }
        }
        // Harder beds stand out as thin broken ledges, never as one line across the face.
        for (bed in 0 until 4) {
            val y = lerp(-height * 0.92f, shoulder * 0.98f, bed / 3f)
            var x = -top * 1.0f
            while (x < top * 0.9f) {
                val length = top * random.range(0.25f, 0.7f)
                val end = (x + length).coerceAtMost(top)
                val drop = random.range(-1.5f, 1.5f)
                print(tone = 0.5f, light = 0.44f) {
                    polygon(
                        x,
                        y + drop,
                        end,
                        y + drop - 0.6f,
                        end - 2f,
                        y + drop + 1.5f,
                        x + 2f,
                        y + drop + 1.9f,
                    )
                }
                x = end + top * random.range(0.05f, 0.3f)
            }
        }
        // Scree fans out below the wall.
        repeat(6) {
            val x = random.range(-1f, 0.9f) * top
            val spread = random.range(5f, 13f)
            val slide = x / top * (base - top) * 0.7f
            print(tone = if (x > top * 0.3f) 0.8f else 0.1f, light = if (x > top * 0.3f) 0.42f else 0.50f, foot = 0.48f) {
                polygon(x, shoulder * random.range(0.7f, 0.95f), x + slide + spread, 30f, x + slide - spread, 30f)
            }
        }
    }

    private fun cliff(
        random: SeededRandom,
        top: Float,
        base: Float,
        height: Float,
        shoulder: Float,
    ): List<Pair<Float, Float>> =
        List(17) { i ->
            val t = i / 16f
            if (t < 0.55f) {
                val s = t / 0.55f
                top * (0.96f + 0.12f * s) + random.range(-1.8f, 1.8f) to lerp(-height, shoulder, s)
            } else {
                val s = (t - 0.55f) / 0.45f
                lerp(top * 1.1f, base, s) + random.range(-2f, 2f) to lerp(shoulder, 44f, s)
            }
        }

    private fun Path.closed(
        west: List<Pair<Float, Float>>,
        east: List<Pair<Float, Float>>,
    ) {
        moveTo(west[0].first, west[0].second)
        for (i in 1..west.lastIndex) lineTo(west[i].first, west[i].second)
        for (i in east.lastIndex downTo 0) lineTo(east[i].first, east[i].second)
        close()
    }

    private fun boulder(
        id: String,
        seed: Int,
        width: Float,
        height: Float,
    ) = cutout(id, Ink.ROAD, Ink.WALL, lift = 0.5f) {
        val random = SeededRandom(seed)

        fun rim(
            scale: Float,
            dx: Float,
            dy: Float,
        ) = FloatArray(18) { i ->
            val angle = Math.PI * (i / 2) / 8.0
            val r = scale * random.range(0.84f, 1.05f)
            if (i % 2 == 0) dx - kotlin.math.cos(angle).toFloat() * width * r else dy - kotlin.math.sin(angle).toFloat() * height * r + 5f
        }
        sheet(tone = 0.18f, light = 0.44f, foot = 0.38f, crisp = false, dissolve = 0.2f) { polygon(*rim(1f, 0f, 0f)) }
        print(tone = 0.30f, light = 0.52f, foot = 0.44f) { polygon(*rim(0.74f, -width * 0.16f, -height * 0.12f)) }
        print(tone = 0.42f, light = 0.55f, foot = 0.50f) { polygon(*rim(0.4f, -width * 0.26f, -height * 0.42f)) }
    }
}
