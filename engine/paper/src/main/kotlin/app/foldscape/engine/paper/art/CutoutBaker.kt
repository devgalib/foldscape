package app.foldscape.engine.paper.art

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import java.nio.ByteBuffer
import kotlin.math.ceil
import kotlin.math.floor

/** Where a baked cutout sits: pixels in the atlas, and its box around the origin in art units. */
internal class BakePlan(
    val cutout: Cutout,
    density: Float,
) {
    /** Room for the blurred shadow on every side. */
    val shadowRadius = SHADOW_RADIUS * cutout.lift * density
    val shadowDrop = SHADOW_DROP * cutout.lift * density
    private val pad = ceil(shadowRadius + shadowDrop) + 2f
    val originX = -floor(cutout.bounds.left * density) + pad
    val originY = -floor(cutout.bounds.top * density) + pad
    val width = (originX + ceil(cutout.bounds.right * density) + pad).toInt()
    val height = (originY + ceil(cutout.bounds.bottom * density) + pad).toInt()

    private companion object {
        const val SHADOW_RADIUS = 13f
        const val SHADOW_DROP = 4f
    }
}

/**
 * Turns vector paths into the four-channel texels the paper shader reads.
 *
 * | channel | meaning                                         |
 * |---------|-------------------------------------------------|
 * | R       | mix from main ink to detail ink                 |
 * | G       | light, 0.5 is neutral: bevels and inner shadows |
 * | B       | shadow cast on whatever lies behind             |
 * | A       | coverage of the paper                           |
 *
 * R and G are premultiplied by A. Because the texture holds no colour, a single bake serves
 * every palette, hour and season.
 */
internal class CutoutBaker(
    private val density: Float,
) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP) }
    private val edge =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        }

    // Shared by all cutouts of an atlas, so that baking a hundred of them leaves no pile of garbage.
    private var toneBytes = ByteArray(0)
    private var lightBytes = ByteArray(0)
    private var shadowBytes = ByteArray(0)

    /** Bakes [plan] and writes it into [atlas] at pixel ([x], [y]). */
    fun bake(
        plan: BakePlan,
        atlas: ByteBuffer,
        atlasWidth: Int,
        x: Int,
        y: Int,
    ) {
        val tone = Bitmap.createBitmap(plan.width, plan.height, Bitmap.Config.ARGB_8888)
        val light = Bitmap.createBitmap(plan.width, plan.height, Bitmap.Config.ARGB_8888)
        val shadow = Bitmap.createBitmap(plan.width, plan.height, Bitmap.Config.ARGB_8888)
        val shape = plan.cutout.light
        if (shape != null) {
            paintLight(plan, shape, Canvas(tone), Canvas(light))
        } else {
            paintPaper(plan, Canvas(tone), Canvas(light))
            castShadow(plan, tone, Canvas(shadow))
        }
        merge(tone, light, shadow, atlas, atlasWidth, x, y)
        tone.recycle()
        light.recycle()
        shadow.recycle()
    }

    private fun paintPaper(
        plan: BakePlan,
        tone: Canvas,
        light: Canvas,
    ) {
        val toPixels =
            Matrix().apply {
                setScale(density, density)
                postTranslate(plan.originX, plan.originY)
            }
        val path = Path()
        val box = RectF()
        val hairline = 0.5f * density.coerceIn(1f, 3f)
        plan.cutout.sheets.forEachIndexed { index, sheet ->
            sheet.path.transform(toPixels, path)
            if (index > 0 && sheet.lift > 0f) {
                val reach = 8f * density * sheet.lift * plan.cutout.lift.coerceAtLeast(0.35f)
                shade.maskFilter = BlurMaskFilter(reach.coerceAtLeast(0.6f), BlurMaskFilter.Blur.NORMAL)
                shade.color = Color.argb(74, 0, 0, 0)
                light.save()
                light.translate(reach * 0.12f, reach * 0.34f)
                light.drawPath(path, shade)
                light.restore()
            }
            path.computeBounds(box, true)
            fill.maskFilter = if (sheet.soft > 0f) BlurMaskFilter(sheet.soft * density, BlurMaskFilter.Blur.NORMAL) else null
            load(gray(sheet.tone), gray(sheet.tone), sheet.dissolve, box)
            tone.drawPath(path, fill)
            load(gray(sheet.light), gray(sheet.foot), sheet.dissolve, box)
            light.drawPath(path, fill)
            fill.shader = null
            fill.maskFilter = null
            if (sheet.crisp) edge(light, path, hairline)
        }
    }

    /** Prepares [fill] with a vertical gradient over [box]. */
    private fun load(
        top: Int,
        bottom: Int,
        dissolve: Float,
        box: RectF,
    ) {
        fill.color = Color.WHITE
        fill.shader =
            if (dissolve > 0f) {
                val clear = bottom and 0x00FFFFFF
                val colors = intArrayOf(top, bottom, clear)
                LinearGradient(0f, box.top, 0f, box.bottom, colors, floatArrayOf(0f, 1f - dissolve, 1f), Shader.TileMode.CLAMP)
            } else {
                LinearGradient(0f, box.top, 0f, box.bottom, top, bottom, Shader.TileMode.CLAMP)
            }
    }

    /**
     * A hairline of light along the upper-left cut.
     *
     * It is deliberately faint. Anything stronger turns paper into moulded plastic.
     */
    private fun edge(
        canvas: Canvas,
        path: Path,
        width: Float,
    ) {
        canvas.save()
        canvas.clipPath(path)
        canvas.translate(width * 0.4f, width * 0.6f)
        edge.strokeWidth = width * 1.6f
        edge.color = Color.argb(44, 255, 255, 255)
        canvas.drawPath(path, edge)
        canvas.restore()
    }

    private fun castShadow(
        plan: BakePlan,
        silhouette: Bitmap,
        canvas: Canvas,
    ) {
        if (plan.shadowRadius < 0.5f) return
        val blur = Paint().apply { maskFilter = BlurMaskFilter(plan.shadowRadius, BlurMaskFilter.Blur.NORMAL) }
        val offset = IntArray(2)
        val mask = silhouette.extractAlpha(blur, offset)
        val paint = Paint().apply { color = Color.WHITE }
        canvas.drawBitmap(mask, offset[0].toFloat(), offset[1] + plan.shadowDrop, paint)
        mask.recycle()
    }

    private fun paintLight(
        plan: BakePlan,
        shape: LightShape,
        tone: Canvas,
        light: Canvas,
    ) {
        val box = shape.bounds
        val cone = shape.form == LightShape.Form.CONE
        val left = plan.originX + box.left * density
        val centerY = plan.originY + box.centerY() * density
        val width = box.width() * density
        val halfHeight = box.height() * density / 2f
        val stops = floatArrayOf(0f, 0.25f, 0.55f, 1f)
        val alphas = intArrayOf(255, 130, 40, 0)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        fun ramp(value: Int) = IntArray(4) { Color.argb(alphas[it], value, value, value) }

        fun shader(value: Int): Shader =
            if (cone) {
                LinearGradient(left, 0f, left + width, 0f, ramp(value), stops, Shader.TileMode.CLAMP)
            } else {
                RadialGradient(0f, 0f, 1f, ramp(value), stops, Shader.TileMode.CLAMP).apply {
                    setLocalMatrix(
                        Matrix().apply {
                            setScale(width / 2f, halfHeight)
                            postTranslate(left + width / 2f, centerY)
                        },
                    )
                }
            }

        val path = Path()
        if (cone) {
            path.moveTo(left, centerY - halfHeight * 0.06f)
            path.lineTo(left + width, centerY - halfHeight * 0.72f)
            path.lineTo(left + width, centerY + halfHeight * 0.72f)
            path.lineTo(left, centerY + halfHeight * 0.06f)
            path.close()
            paint.maskFilter = BlurMaskFilter(maxOf(1f, halfHeight * 0.16f), BlurMaskFilter.Blur.NORMAL)
        } else {
            path.addOval(RectF(left, centerY - halfHeight, left + width, centerY + halfHeight), Path.Direction.CW)
        }
        paint.shader = shader(0)
        tone.drawPath(path, paint)
        paint.shader = shader(128)
        light.drawPath(path, paint)
    }

    private fun merge(
        tone: Bitmap,
        light: Bitmap,
        shadow: Bitmap,
        atlas: ByteBuffer,
        atlasWidth: Int,
        x: Int,
        y: Int,
    ) {
        val bytes = tone.width * tone.height * 4
        if (toneBytes.size < bytes) {
            toneBytes = ByteArray(bytes)
            lightBytes = ByteArray(bytes)
            shadowBytes = ByteArray(bytes)
        }
        tone.copyPixelsToBuffer(ByteBuffer.wrap(toneBytes))
        light.copyPixelsToBuffer(ByteBuffer.wrap(lightBytes))
        shadow.copyPixelsToBuffer(ByteBuffer.wrap(shadowBytes))
        // ARGB_8888 is laid out as R, G, B, A in memory.
        for (i in 0 until bytes step 4) {
            toneBytes[i + 1] = lightBytes[i]
            toneBytes[i + 2] = shadowBytes[i + 3]
        }
        val rowBytes = tone.width * 4
        for (row in 0 until tone.height) {
            atlas.position(((y + row) * atlasWidth + x) * 4)
            atlas.put(toneBytes, row * rowBytes, rowBytes)
        }
        atlas.position(0)
    }

    private fun gray(value: Float): Int {
        val level = (value * 255f).toInt().coerceIn(0, 255)
        return Color.rgb(level, level, level)
    }
}
