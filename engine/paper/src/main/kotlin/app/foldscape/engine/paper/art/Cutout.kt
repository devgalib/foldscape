package app.foldscape.engine.paper.art

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import app.foldscape.engine.paper.Ink

/** One piece of paper inside a [Cutout]. Later sheets lie on top of earlier ones. */
internal class Sheet(
    val path: Path,
    /** 0 uses the cutout's main ink, 1 its detail ink, values between mix them. */
    val tone: Float,
    /** Brightness at the top of the sheet: 0.5 is neutral. */
    val light: Float,
    /** Brightness at the bottom, for form without outlines. */
    val foot: Float,
    /** Height above the sheet below, as a multiple of the usual paper gap. Zero is printed on. */
    val lift: Float,
    /** Catches a hairline of light on its cut edge. Foliage is too fine for that. */
    val crisp: Boolean,
    /**
     * Part of the height, from the bottom up, over which the sheet melts away. Clouds use most of
     * it. Plants and stones use a little, so that they grow out of the ground instead of standing on it.
     */
    val dissolve: Float,
    /** Blur of the edge in art units, for vapour. Paper has none. */
    val soft: Float = 0f,
)

/** How a [Part] moves relative to the piece it is attached to. */
enum class Motion {
    FIXED,

    /** Turns with distance travelled or with the wind. */
    SPIN,

    /** Swings to both sides, like a leg from the hip. */
    SWING,

    /** Bends one way only, like a knee. */
    BEND,

    /** Folds up and down, like a wing. */
    FLAP,
}

/** Another cutout pinned to this one: a wheel, a wing, a leg, a window, a lamp. */
class Part(
    val art: String,
    val x: Float,
    val y: Float,
    val motion: Motion,
    val behind: Boolean,
    val scale: Float,
    /** Swing or flap amplitude in radians. */
    val swing: Float,
    /** Offset within the gait cycle, 0..1. */
    val phase: Float,
    /** Resting angle in radians. */
    val angle: Float,
    val ink: Ink?,
    val child: Part?,
    /** Only shown while it rains, like an umbrella. */
    val inRain: Boolean = false,
)

/**
 * Vector artwork for one element.
 *
 * Coordinates are in art units, with 1000 units to the height of the screen, y pointing down and
 * the origin where the piece stands or pivots. Bounds are measured from the paths.
 */
class Cutout internal constructor(
    val id: String,
    val ink: Ink,
    val detail: Ink,
    internal val sheets: List<Sheet>,
    val parts: List<Part>,
    /** Shadow reach as a multiple of the default. Small pieces need shorter shadows. */
    internal val lift: Float,
    /** Soft light sprites skip paper shading and are blended additively. */
    internal val light: LightShape?,
) {
    internal val bounds: RectF =
        RectF().also { union ->
            light?.let { union.union(it.bounds) }
            val box = RectF()
            for (sheet in sheets) {
                sheet.path.computeBounds(box, true)
                box.inset(-1.6f * sheet.soft, -1.6f * sheet.soft)
                union.union(box)
            }
        }
    val isLight: Boolean get() = light?.additive == true
}

/** Gradient shapes for lamps, painted as intensity instead of paper. */
internal class LightShape(
    val bounds: RectF,
    val form: Form = Form.OVAL,
    /** False for smoke and mist, which cover what is behind them instead of brightening it. */
    val additive: Boolean = true,
) {
    enum class Form {
        /** Fades from the centre to the edge of the box. */
        OVAL,

        /** Fades from the left edge while it fans out. */
        CONE,
    }
}

@DslMarker
annotation class CutoutDsl

/** Builds a [Cutout]. See `themes/.../art` for examples. */
@CutoutDsl
class CutoutBuilder internal constructor() {
    internal val sheets = ArrayList<Sheet>()
    internal val parts = ArrayList<Part>()

    /** Glues on a sheet of paper. It casts a shadow on whatever is already there. */
    fun sheet(
        tone: Float = 0f,
        light: Float = 0.5f,
        foot: Float = light,
        lift: Float = 1f,
        crisp: Boolean = true,
        dissolve: Float = 0f,
        soft: Float = 0f,
        draw: Path.() -> Unit,
    ) {
        sheets += Sheet(Path().apply(draw), tone, light, foot, lift, crisp, dissolve, soft)
    }

    /** Prints flat detail onto the paper, without an edge or a shadow. */
    fun print(
        tone: Float = 1f,
        light: Float = 0.5f,
        foot: Float = light,
        draw: Path.() -> Unit,
    ) = sheet(tone, light, foot, lift = 0f, crisp = false, draw = draw)

    /** A thin strip of paper following a line. */
    fun strip(
        width: Float,
        tone: Float = 1f,
        light: Float = 0.5f,
        lift: Float = 0f,
        draw: Path.() -> Unit,
    ) {
        val pen =
            Paint().apply {
                style = Paint.Style.STROKE
                strokeWidth = width
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
        val outline = Path()
        pen.getFillPath(Path().apply(draw), outline)
        sheets += Sheet(outline, tone, light, light, lift, crisp = false, dissolve = 0f)
    }

    fun part(
        art: String,
        x: Float,
        y: Float,
        motion: Motion = Motion.FIXED,
        behind: Boolean = false,
        scale: Float = 1f,
        swing: Float = 0f,
        phase: Float = 0f,
        angle: Float = 0f,
        ink: Ink? = null,
        child: Part? = null,
        inRain: Boolean = false,
    ) {
        parts += Part(art, x, y, motion, behind, scale, swing, phase, angle, ink, child, inRain)
    }
}

fun cutout(
    id: String,
    ink: Ink,
    detail: Ink = Ink.DARK,
    lift: Float = 1f,
    build: CutoutBuilder.() -> Unit,
): Cutout {
    val builder = CutoutBuilder().apply(build)
    return Cutout(id, ink, detail, builder.sheets, builder.parts, lift, light = null)
}

/** A round lamp halo of the given [radius]. */
fun halo(
    id: String,
    radius: Float,
    ink: Ink = Ink.GLOW,
): Cutout {
    val shape = LightShape(RectF(-radius, -radius, radius, radius))
    return Cutout(id, ink, ink, emptyList(), emptyList(), 0f, shape)
}

/** A soft round puff of the given [radius], for smoke. */
fun puff(
    id: String,
    radius: Float,
    ink: Ink,
): Cutout {
    val shape = LightShape(RectF(-radius, -radius, radius, radius), additive = false)
    return Cutout(id, ink, ink, emptyList(), emptyList(), 0f, shape)
}

/** A soft upright streak, for rain and falling water. */
fun streak(
    id: String,
    halfWidth: Float,
    halfHeight: Float,
    ink: Ink,
): Cutout {
    val shape = LightShape(RectF(-halfWidth, -halfHeight, halfWidth, halfHeight), additive = false)
    return Cutout(id, ink, ink, emptyList(), emptyList(), 0f, shape)
}

/** A beam that starts at the origin and fans out to the right. */
fun cone(
    id: String,
    length: Float,
    spread: Float,
    ink: Ink = Ink.BEAM,
): Cutout {
    val shape = LightShape(RectF(0f, -spread, length, spread), LightShape.Form.CONE)
    return Cutout(id, ink, ink, emptyList(), emptyList(), 0f, shape)
}
