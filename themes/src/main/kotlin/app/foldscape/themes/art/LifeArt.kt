package app.foldscape.themes.art

import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.art.Cutout
import app.foldscape.engine.paper.art.CutoutBuilder
import app.foldscape.engine.paper.art.Motion
import app.foldscape.engine.paper.art.Part
import app.foldscape.engine.paper.art.blob
import app.foldscape.engine.paper.art.box
import app.foldscape.engine.paper.art.cutout
import app.foldscape.engine.paper.art.disc
import app.foldscape.engine.paper.art.polygon

/**
 * People and animals, built from jointed parts so that they walk, run and fly.
 *
 * Adults are eight heads tall and stand 45 units high. Faces are left out: at this size a
 * silhouette with the right posture is far more lifelike than two dots and a smile.
 */
internal object LifeArt {
    /** Thigh and shin. The knee bends while the leg swings forward. */
    private fun leg(
        phase: Float,
        swing: Float,
        knee: Float,
        x: Float = 0f,
        y: Float = -23f,
        length: Float = 11.2f,
        thigh: String = "thigh",
        shin: String = "shin",
    ) = Part(
        art = thigh,
        x = x,
        y = y,
        motion = Motion.SWING,
        behind = true,
        scale = 1f,
        swing = swing,
        phase = phase,
        angle = 0.05f,
        ink = null,
        child = Part(shin, 0f, length, Motion.BEND, true, 1f, knee, phase + 0.25f, 0f, null, null),
    )

    private fun arm(
        phase: Float,
        swing: Float,
        behind: Boolean,
        elbow: Float,
    ) = Part(
        art = "upper_arm",
        x = 0f,
        y = -35.6f,
        motion = Motion.SWING,
        behind = behind,
        scale = 1f,
        swing = swing,
        phase = phase,
        angle = 0f,
        ink = null,
        child = Part("forearm", 0f, 7.6f, Motion.FIXED, behind, 1f, 0f, 0f, elbow, null, null),
    )

    private fun CutoutBuilder.attach(part: Part) =
        part(
            part.art,
            part.x,
            part.y,
            part.motion,
            part.behind,
            part.scale,
            part.swing,
            part.phase,
            part.angle,
            part.ink,
            part.child,
        )

    private enum class Coat { JACKET, LONG, DRESS, SPORT }

    private fun person(
        id: String,
        head: String,
        coat: Coat,
    ) = cutout(id, Ink.ACCENT_1, Ink.DARK, lift = 0.22f) {
        val runs = coat == Coat.SPORT
        val swing = if (runs) 0.78f else 0.40f
        val knee = if (runs) -1.45f else -0.62f
        val elbow = if (runs) 1.55f else 0.22f
        attach(arm(phase = 0f, swing = swing * 0.9f, behind = true, elbow = elbow))
        attach(leg(phase = 0.5f, swing = swing, knee = knee))
        attach(leg(phase = 0f, swing = swing, knee = knee))
        sheet(light = 0.53f, foot = 0.43f, crisp = false) {
            when (coat) {
                Coat.JACKET -> blob(-0.6f, -37.6f, 3f, -36.4f, 3.6f, -30f, 3.1f, -21f, -3f, -21f, -3.4f, -29f, -3.2f, -36f)
                Coat.LONG -> blob(-0.6f, -37.6f, 2.9f, -36.4f, 3.3f, -29f, 4.2f, -14.5f, -4.4f, -14.5f, -3.2f, -29f, -3.1f, -36f)
                Coat.DRESS -> blob(-0.4f, -37.4f, 2.5f, -36.2f, 2.3f, -29f, 5.4f, -15.4f, -5.2f, -15.4f, -2.4f, -29f, -2.6f, -36f)
                Coat.SPORT -> blob(0.2f, -37.6f, 3.1f, -36.2f, 3f, -30f, 2.5f, -22f, -2.7f, -22f, -2.8f, -30f, -2.6f, -36f)
            }
        }
        part(head, if (runs) 1.5f else 0.4f, -37.4f)
        if (!runs) part("umbrella", 4.4f, -30f, inRain = true)
        attach(arm(phase = 0.5f, swing = swing * 0.9f, behind = false, elbow = elbow))
    }

    private fun CutoutBuilder.face() {
        print(tone = 0f, light = 0.44f) { box(-1.1f, -1.6f, 1.1f, 1.2f) }
        print(tone = 0f, light = 0.51f, foot = 0.46f) {
            blob(0.1f, -7.4f, 2.4f, -6.2f, 2.7f, -4.2f, 2f, -1.8f, 0.2f, -1f, -1.8f, -2f, -2.4f, -4.6f, -1.8f, -6.6f)
        }
    }

    private fun people() =
        listOf(
            cutout("thigh", Ink.DARK, Ink.WALL, lift = 0.12f) {
                sheet(light = 0.53f, foot = 0.48f, crisp = false) { polygon(-2.1f, -1.6f, 2.2f, -1.6f, 1.6f, 11.8f, -1.5f, 11.8f) }
            },
            cutout("shin", Ink.DARK, Ink.TRUNK, lift = 0.12f) {
                sheet(light = 0.50f, foot = 0.46f, crisp = false) { polygon(-1.5f, -0.8f, 1.6f, -0.8f, 1.05f, 10f, -1.1f, 10f) }
                print(tone = 0.8f, light = 0.42f) { blob(-1.5f, 9f, 1f, 9f, 3.8f, 10.6f, 3.9f, 11.6f, -1.6f, 11.6f) }
            },
            cutout("upper_arm", Ink.ACCENT_1, Ink.SKIN, lift = 0.1f) {
                sheet(light = 0.49f, foot = 0.43f, crisp = false) { polygon(-1.5f, -0.8f, 1.5f, -0.8f, 1.2f, 8f, -1.2f, 8f) }
            },
            cutout("forearm", Ink.ACCENT_1, Ink.SKIN, lift = 0.1f) {
                sheet(light = 0.45f, foot = 0.42f, crisp = false) { polygon(-1.2f, -0.4f, 1.2f, -0.4f, 0.9f, 6.6f, -0.9f, 6.6f) }
                print(tone = 1f, light = 0.49f) { blob(-0.9f, 6.3f, 0.9f, 6.3f, 0.8f, 8.6f, -0.6f, 8.8f) }
            },
            cutout("head_short", Ink.SKIN, Ink.DARK, lift = 0.12f) {
                face()
                print(
                    tone = 0.95f,
                    light = 0.50f,
                ) { blob(-2.7f, -3.8f, -2.7f, -6.8f, -0.4f, -8.3f, 2.2f, -7.2f, 2.5f, -5.8f, 0.4f, -6f, -1f, -4.2f) }
            },
            cutout("head_hat", Ink.SKIN, Ink.TRUNK, lift = 0.12f) {
                face()
                print(tone = 1f, light = 0.47f) {
                    polygon(-4.4f, -5.5f, -2.6f, -6f, -2.1f, -8.6f, 2f, -8.6f, 2.4f, -6f, 4.4f, -5.4f, 4.3f, -4.9f, -4.3f, -4.9f)
                }
            },
            cutout("head_long", Ink.SKIN, Ink.TRUNK, lift = 0.12f) {
                face()
                print(tone = 1f, light = 0.46f) {
                    blob(-1f, -8.2f, 2f, -7.3f, 2.4f, -5.9f, 0f, -5.8f, -0.8f, -3f, -1.4f, 2.6f, -3.7f, 2f, -3.4f, -3.6f, -2.9f, -6.8f)
                }
            },
            cutout("head_tied", Ink.SKIN, Ink.TRUNK, lift = 0.12f) {
                face()
                print(tone = 1f, light = 0.46f) {
                    blob(-2.7f, -3.8f, -2.7f, -6.8f, -0.4f, -8.2f, 2.2f, -7.2f, 2.4f, -6f, 0.2f, -5.8f, -1f, -4.2f)
                    blob(-2.4f, -6.4f, -5f, -5.6f, -6.4f, -2.6f, -5f, -3f, -3.2f, -4.8f)
                }
            },
            person("walker_a", "head_short", Coat.JACKET),
            person("walker_b", "head_long", Coat.LONG),
            person("walker_c", "head_hat", Coat.LONG),
            person("walker_d", "head_tied", Coat.DRESS),
            person("runner_a", "head_short", Coat.SPORT),
            person("runner_b", "head_tied", Coat.SPORT),
        )

    private fun animals() =
        listOf(
            cutout("dog", Ink.TRUNK, Ink.WALL, lift = 0.2f) {
                for ((x, phase) in listOf(-6.4f to 0.5f, 6f to 0f, -5.4f to 0f, 7f to 0.5f)) {
                    part("dog_leg", x, -8.4f, Motion.SWING, behind = true, swing = 0.5f, phase = phase)
                }
                part("dog_tail", -8.4f, -12.6f, Motion.SWING, behind = true, swing = 0.3f)
                sheet(light = 0.52f, foot = 0.42f, crisp = false) {
                    blob(
                        -9f,
                        -13.4f,
                        -2f,
                        -13.2f,
                        6f,
                        -14f,
                        9f,
                        -17.4f,
                        12f,
                        -19.4f,
                        14.4f,
                        -18f,
                        18f,
                        -16.4f,
                        17.6f,
                        -15f,
                        13.6f,
                        -14.6f,
                        11f,
                        -12f,
                        8.6f,
                        -8f,
                        3f,
                        -8.4f,
                        -4f,
                        -9.4f,
                        -8.6f,
                        -8f,
                    )
                }
                print(tone = 0f, light = 0.36f) { polygon(10f, -18.6f, 12.4f, -19f, 11f, -14.6f) }
            },
            cutout("dog_leg", Ink.TRUNK, Ink.WALL, lift = 0.1f) {
                sheet(light = 0.46f, crisp = false) { polygon(-1.3f, -1f, 1.4f, -1f, 0.8f, 5f, 1.8f, 8.4f, -0.8f, 8.4f, -0.6f, 5f) }
            },
            cutout("dog_tail", Ink.TRUNK, Ink.WALL, lift = 0.1f) {
                sheet(light = 0.47f, crisp = false) { polygon(1f, -1f, 1f, 1f, -6f, -3f, -9f, -7f) }
            },
            cutout("camel", Ink.WOOD, Ink.WALL, lift = 0.3f) {
                for ((x, phase) in listOf(-15f to 0.5f, 12f to 0.25f, -13f to 0f, 14f to 0.75f)) {
                    attach(leg(phase, 0.26f, -0.42f, x, y = -31f, length = 15f, thigh = "camel_thigh", shin = "camel_shin"))
                }
                sheet(light = 0.53f, foot = 0.41f, crisp = false) {
                    blob(
                        -21f,
                        -40f,
                        -16f,
                        -47f,
                        -7f,
                        -52f,
                        0f,
                        -61f,
                        6f,
                        -53f,
                        15f,
                        -48f,
                        21f,
                        -43f,
                        26f,
                        -44f,
                        30f,
                        -54f,
                        32f,
                        -66f,
                        36f,
                        -71f,
                        42f,
                        -69f,
                        47f,
                        -66f,
                        46f,
                        -63f,
                        39f,
                        -63f,
                        36.6f,
                        -56f,
                        34f,
                        -42f,
                        26f,
                        -35f,
                        14f,
                        -30f,
                        -4f,
                        -28.6f,
                        -17f,
                        -31f,
                    )
                }
                sheet(
                    tone = 0.8f,
                    light = 0.40f,
                    foot = 0.36f,
                    lift = 0.3f,
                    crisp = false,
                ) { polygon(-9f, -52f, 8f, -52f, 11f, -36f, -12f, -36f) }
                strip(0.7f, tone = 0.3f, light = 0.34f) {
                    moveTo(-11f, -40f)
                    lineTo(10f, -40f)
                }
            },
            cutout("camel_thigh", Ink.WOOD, Ink.WALL, lift = 0.12f) {
                sheet(light = 0.47f, foot = 0.44f, crisp = false) { polygon(-4.4f, -4f, 4f, -4f, 1.6f, 15.6f, -1.5f, 15.6f) }
            },
            cutout("camel_shin", Ink.WOOD, Ink.WALL, lift = 0.12f) {
                sheet(light = 0.44f, crisp = false) { polygon(-1.5f, -1f, 1.6f, -1f, 1f, 13f, 3f, 16f, -1.8f, 16f, -1f, 13f) }
            },
            // Slender gull-like silhouette, darker towards the wing tips.
            cutout("bird", Ink.DARK, Ink.WALL, lift = 0.2f) {
                part("wing_far", 2f, -1f, Motion.FLAP, behind = true)
                sheet(tone = 0.25f, light = 0.50f, foot = 0.44f, crisp = false) {
                    blob(-14f, 0.2f, -7f, -1.4f, 2f, -2.8f, 8f, -3f, 11.6f, -1f, 7f, 1.2f, -2f, 1.6f, -8f, 1f)
                }
                part("wing", 0.6f, -0.6f, Motion.FLAP)
            },
            cutout("wing", Ink.DARK, Ink.WALL, lift = 0.1f) {
                sheet(tone = 0.24f, light = 0.44f, foot = 0.52f, crisp = false) {
                    moveTo(-5f, 1f)
                    cubicTo(-6f, -8f, -10f, -17f, -24f, -29f)
                    cubicTo(-12f, -25f, 1f, -17f, 5.4f, 0.6f)
                    close()
                }
            },
            cutout("wing_far", Ink.DARK, Ink.WALL, lift = 0.1f) {
                sheet(tone = 0.12f, light = 0.42f, foot = 0.48f, crisp = false) {
                    moveTo(-4f, 1f)
                    cubicTo(-3f, -10f, 3f, -19f, 13f, -27f)
                    cubicTo(9f, -17f, 7f, -8f, 5f, 0.6f)
                    close()
                }
            },
            cutout("fish", Ink.WATER_1, Ink.DARK, lift = 0.25f) {
                sheet(light = 0.44f, crisp = false) { polygon(-11f, 0f, -19f, -5.4f, -17f, 0f, -19f, 5.4f) }
                sheet(light = 0.56f, foot = 0.48f, crisp = false) { blob(-13f, 0f, -3f, -4.6f, 8f, -3.8f, 14f, 0f, 8f, 3.4f, -3f, 4f) }
                print(tone = 0.55f, light = 0.48f) { blob(-12f, -0.4f, -3f, -4.4f, 8f, -3.6f, 13f, -0.6f, 4f, -1.6f, -6f, -1.2f) }
            },
            cutout("whale", Ink.ACCENT_3, Ink.WALL, lift = 0.5f) {
                sheet(light = 0.43f, foot = 0.38f, crisp = false) {
                    blob(-58f, -1f, -74f, -13f, -88f, -18f, -80f, -6f, -72f, 1f, -84f, 9f, -88f, 16f, -72f, 9f, -58f, 4f)
                }
                sheet(light = 0.52f, foot = 0.38f, crisp = false) {
                    blob(
                        -66f,
                        1f,
                        -40f,
                        -8f,
                        -12f,
                        -16f,
                        -4f,
                        -20.6f,
                        2f,
                        -17f,
                        30f,
                        -18f,
                        56f,
                        -8f,
                        66f,
                        1f,
                        54f,
                        9f,
                        24f,
                        15f,
                        -14f,
                        12f,
                        -44f,
                        6f,
                    )
                }
                print(tone = 0.8f, light = 0.46f) { blob(-6f, 10f, 24f, 6f, 64f, 2f, 54f, 9f, 24f, 14.6f) }
                for (i in 0 until 6) {
                    strip(0.4f, tone = 0.25f, light = 0.42f) {
                        moveTo(2f + i * 5f, 12.6f - i * 0.5f)
                        lineTo(
                            58f - i * 1.5f,
                            5f + i * 0.8f,
                        )
                    }
                }
                sheet(light = 0.45f, foot = 0.37f, lift = 0.5f, crisp = false) { blob(16f, 7f, 25f, 8f, 14f, 21f, -4f, 28f, 2f, 18f) }
                print(tone = 0f, light = 0.12f) { disc(43f, -0.6f, 1.1f) }
            },
        )

    /** A visitor in kimono: straight fall of cloth, wide sleeves, a sash tied behind. */
    private fun kimono() =
        listOf(
            cutout("walker_kimono", Ink.ACCENT_1, Ink.WALL, lift = 0.22f) {
                attach(leg(phase = 0.5f, swing = 0.16f, knee = -0.3f))
                attach(leg(phase = 0f, swing = 0.16f, knee = -0.3f))
                sheet(light = 0.53f, foot = 0.45f, crisp = false) {
                    blob(-0.4f, -37.4f, 2.6f, -36f, 2.9f, -28f, 3f, -16f, 3.6f, -4f, -3.8f, -4f, -3.2f, -16f, -2.9f, -29f, -2.8f, -36f)
                }
                print(tone = 0.85f, light = 0.46f) { box(-3f, -29.4f, 3f, -24.6f) }
                print(tone = 0.7f, light = 0.42f) { blob(-3f, -29.4f, -5.6f, -30f, -5.8f, -25f, -3f, -24.6f) }
                print(tone = 0.9f, light = 0.52f) { polygon(0.4f, -37.4f, 2.4f, -36.4f, 1.4f, -31f) }
                part("head_tied", 0.4f, -37.4f)
                part("umbrella", 4.4f, -30f, inRain = true)
                part("sleeve", 0f, -35f, Motion.SWING, swing = 0.12f)
            },
            cutout("sleeve", Ink.ACCENT_1, Ink.SKIN, lift = 0.1f) {
                print(tone = 1f, light = 0.5f) { disc(2.6f, 11.4f, 1.1f) }
                sheet(light = 0.48f, foot = 0.42f, crisp = false) { polygon(-1.4f, -1f, 1.6f, -1f, 3.4f, 10.8f, 0.8f, 17f, -2.2f, 15.6f) }
            },
        )

    val all: List<Cutout> = people() + kimono() + animals()
}
