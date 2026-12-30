package app.foldscape.themes.art

import android.graphics.Path
import android.graphics.RectF
import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.art.Cutout
import app.foldscape.engine.paper.art.CutoutBuilder
import app.foldscape.engine.paper.art.cone
import app.foldscape.engine.paper.art.cutout
import app.foldscape.engine.paper.art.disc
import app.foldscape.engine.paper.art.puff
import app.foldscape.engine.paper.art.streak

/** Rain, snow, lightning, sunbeams and falling water. */
internal object WeatherArt {
    val all: List<Cutout> =
        listOf(
            streak("drop", 3f, 22f, Ink.CLOUD),
            cutout("flake", Ink.CLOUD, lift = 0f) { print(tone = 0f) { disc(0f, 0f, 9f) } },
            puff("flake_near", 13f, Ink.CLOUD),
            cone("sun_ray", 640f, 62f, Ink.SUN_GLOW),
            bolt(),
            ceiling(),
            cutout("ripple", Ink.CLOUD, lift = 0f) { strip(1.5f, tone = 0f) { addCircle(0f, 0f, 9f, Path.Direction.CW) } },
            puff("glint", 12f, Ink.CLOUD),
            veil(),
            streak("fall_pulse", 5f, 24f, Ink.FOAM),
            puff("fall_spray", 26f, Ink.FOAM),
            umbrella(),
        )

    /** A forked discharge. Each fork leaves the main channel and dies out in thinner forks of its own. */
    private fun bolt() =
        cutout("bolt", Ink.CLOUD, Ink.SUN, lift = 0f) {
            val random = SeededRandom(23)
            fork(random, 0f, 0f, 30f, 390f, width = 1.7f, depth = 0)
        }

    private fun CutoutBuilder.fork(
        random: SeededRandom,
        x: Float,
        y: Float,
        dx: Float,
        dy: Float,
        width: Float,
        depth: Int,
    ) {
        val steps = (dy / 7f).toInt().coerceAtLeast(5)
        var stray = 0f
        val channel =
            List(steps + 1) { i ->
                val t = i / steps.toFloat()
                // A random walk wanders like a real discharge; independent jitter would zigzag.
                if (i > 0) stray = stray * 0.86f + random.range(-1f, 1f) * 5.4f
                x + dx * t + stray to y + dy * t + random.range(-1.5f, 1.5f)
            }
        // Drawn in three lengths, so the channel thins as it runs out.
        for (part in 1..3) {
            strip(width * (1.25f - 0.3f * part), tone = 0f, light = 0.62f) { trace(channel.take(2 + (steps - 1) * part / 3)) }
        }
        if (depth == 2) return
        repeat(if (depth == 0) 7 else 2) {
            val (fx, fy) = channel[1 + random.index(steps - 2)]
            val side = if (random.nextFloat() < 0.5f) -1f else 1f
            val reach = dy * random.range(0.12f, 0.34f)
            fork(random, fx, fy, side * reach * random.range(0.5f, 1.1f), reach, width * 0.5f, depth + 1)
        }
    }

    /** Low cloud seen from below: rows of soft bellies, darker the nearer they hang. */
    private fun ceiling() =
        cutout("ceiling", Ink.CLOUD_SHADE, Ink.RANGE_SHADE, lift = 0.7f) {
            val random = SeededRandom(41)
            for (row in 0 until 5) {
                val level = 150f - row * 34f
                sheet(
                    tone = 0.05f + row * 0.13f,
                    light = 0.40f,
                    foot = 0.53f - row * 0.008f,
                    lift = 0f,
                    crisp = false,
                    soft = 13f - row,
                ) {
                    for (i in 0 until 13) {
                        val x = -300f + (i + random.range(0.1f, 0.9f)) * 46f
                        val rx = random.range(44f, 92f)
                        // Shorter towards the ends, so that neighbouring banks merge without a seam.
                        val low = level * random.range(0.70f, 1f) * (1f - 0.7f * (x / 320f) * (x / 320f)) - 8f
                        addOval(RectF(x - rx, low - rx * 0.62f, x + rx, low), Path.Direction.CW)
                        addRect(x - rx * 0.7f, -70f, x + rx * 0.7f, low - rx * 0.3f, Path.Direction.CW)
                    }
                }
            }
        }

    private fun Path.trace(points: List<Pair<Float, Float>>) {
        moveTo(points[0].first, points[0].second)
        for (i in 1..points.lastIndex) lineTo(points[i].first, points[i].second)
    }

    /** The standing part of a waterfall: many fine threads of unequal length and brightness. */
    private fun veil() =
        cutout("fall_veil", Ink.FOAM, Ink.WATER_1, lift = 0f) {
            val random = SeededRandom(12)
            threads(random, count = 9, width = 5f, tone = 0.75f, light = 0.46f, melt = 0.35f)
            threads(random, count = 16, width = 2.6f, tone = 0.35f, light = 0.50f, melt = 0.5f)
            threads(random, count = 22, width = 1.2f, tone = 0f, light = 0.55f, melt = 0.6f)
        }

    private fun CutoutBuilder.threads(
        random: SeededRandom,
        count: Int,
        width: Float,
        tone: Float,
        light: Float,
        melt: Float,
    ) = repeat(count) {
        val x = random.range(-1f, 1f)
        val top = 9f
        val end = 300f * random.range(0.7f, 1f)
        val half = width * random.range(0.5f, 1f) / 2f
        sheet(tone, light, lift = 0f, crisp = false, dissolve = melt) {
            // Threads leave the lip together and drift apart.
            moveTo(x * 9f - half * 0.6f, top - random.range(3f, 9f))
            quadTo(x * 10f - half, end * 0.4f, x * 17f - half * 1.6f, end)
            lineTo(x * 17f + half * 1.6f, end)
            quadTo(x * 10f + half, end * 0.4f, x * 9f + half * 0.6f, top - 6f)
            close()
        }
    }

    /** Held over the head: the origin is the hand. */
    private fun umbrella() =
        cutout("umbrella", Ink.ACCENT_3, Ink.DARK, lift = 0.25f) {
            strip(0.8f, tone = 1f, light = 0.46f) {
                moveTo(0f, 2f)
                lineTo(0f, -22f)
            }
            sheet(light = 0.53f, foot = 0.42f, crisp = false) { canopy(-15f, 15f) }
            print(tone = 0f, light = 0.40f, foot = 0.36f) { canopy(5f, 15f) }
            print(tone = 0f, light = 0.47f, foot = 0.41f) { canopy(-4f, 5f) }
        }

    /** A slice of the ribbed dome between two points of its rim. */
    private fun Path.canopy(
        from: Float,
        to: Float,
    ) {
        moveTo(from, -13f)
        quadTo(from * 0.86f, -21.6f, 0f, -24f)
        quadTo(to * 0.86f, -21.6f, to, -13f)
        quadTo((from + to) / 2f, -15.6f, from, -13f)
        close()
    }
}
