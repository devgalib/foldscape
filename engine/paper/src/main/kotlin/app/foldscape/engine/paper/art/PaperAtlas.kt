package app.foldscape.engine.paper.art

import app.foldscape.engine.core.PackedRect
import app.foldscape.engine.core.ShelfPacker
import app.foldscape.engine.core.shareOut
import app.foldscape.engine.gl.GlTexture
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp

/** A baked cutout: texture coordinates and its box around the origin, in world units, y up. */
class Sprite internal constructor(
    val cutout: Cutout,
    val u0: Float,
    val v0: Float,
    val u1: Float,
    val v1: Float,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

/** Texture strips that give ridges the same edge light and shadow as baked cutouts. */
class RidgeStrips internal constructor(
    val edgeU: Float,
    val fadeU: Float,
    val shadowTop: Float,
    val edgeBottom: Float,
    val fadeTop: Float,
    val fadeBottom: Float,
    /** World-space height of the shadow above a crest and of the lit band below it. */
    val shadowReach: Float,
    val bandDepth: Float,
)

/** Every texel a scene needs. They stay in system memory only until [upload]. */
class PaperAtlas private constructor(
    val width: Int,
    val height: Int,
    pixels: ByteBuffer,
    /** Pixels per art unit after fitting. Never more than requested. */
    val density: Float,
    private val sprites: Map<String, Sprite>,
    val ridge: RidgeStrips,
) {
    private var pixels: ByteBuffer? = pixels

    /**
     * Moves the texels to the GPU, which works once.
     *
     * The copy in system memory can take 16 MB and nobody reads it again, so it is let go here.
     */
    fun upload(): GlTexture {
        val texels = checkNotNull(pixels) { "this atlas has been uploaded before" }
        pixels = null
        return GlTexture.rgba(width, height, texels)
    }

    operator fun contains(id: String): Boolean = id in sprites

    operator fun get(id: String): Sprite = requireNotNull(sprites[id]) { "\"$id\" is not in this atlas" }

    companion object {
        /** Art units per world unit, that is, per screen height. */
        const val UNITS = 1000f
        private const val STRIP_WIDTH = 4
        private const val FADE_HEIGHT = 64
        private val SHAPES =
            listOf(256 to 256, 512 to 256, 512 to 512, 1024 to 512, 1024 to 1024, 2048 to 1024, 2048 to 2048)

        /**
         * Bakes [cutouts] at [requestedDensity] pixels per art unit.
         *
         * When they do not fit in [maxSize] the density is lowered until they do. Very tall
         * screens and weak GPUs get slightly softer paper instead of a failure.
         *
         * @param workers how many threads may share the work
         */
        fun bake(
            cutouts: List<Cutout>,
            requestedDensity: Float,
            maxSize: Int,
            workers: Int = 1,
        ): PaperAtlas {
            var density = requestedDensity
            while (true) {
                val plans = cutouts.map { BakePlan(it, density) }
                val shadow = (16f * density).toInt().coerceAtLeast(4)
                val band = (6f * density).toInt().coerceAtLeast(4)
                val sizes = plans.map { it.width to it.height } + (STRIP_WIDTH to shadow + band) + (STRIP_WIDTH to FADE_HEIGHT)
                for ((width, height) in SHAPES) {
                    if (width > maxSize || height > maxSize) break
                    val rects = ShelfPacker.pack(sizes, width, height) ?: continue
                    return assemble(plans, rects, width, height, density, shadow, band, workers)
                }
                density *= 0.88f
            }
        }

        private fun assemble(
            plans: List<BakePlan>,
            rects: List<PackedRect>,
            width: Int,
            height: Int,
            density: Float,
            shadow: Int,
            band: Int,
            workers: Int,
        ): PaperAtlas {
            val pixels = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
            // Every cutout has its own place in the atlas, so they can be baked in any order.
            shareOut(plans.size, workers, prepare = { CutoutBaker(density) to pixels.duplicate() }) { (baker, target), index ->
                baker.bake(plans[index], target, width, rects[index].x, rects[index].y)
            }
            val unit = density * UNITS
            val sprites =
                plans.withIndex().associate { (index, plan) ->
                    val rect = rects[index]
                    plan.cutout.id to
                        Sprite(
                            cutout = plan.cutout,
                            u0 = rect.x / width.toFloat(),
                            v0 = rect.y / height.toFloat(),
                            u1 = (rect.x + rect.width) / width.toFloat(),
                            v1 = (rect.y + rect.height) / height.toFloat(),
                            left = -plan.originX / unit,
                            top = plan.originY / unit,
                            right = (plan.width - plan.originX) / unit,
                            bottom = (plan.originY - plan.height) / unit,
                        )
                }
            val edge = rects[plans.size]
            val fade = rects[plans.size + 1]
            paintEdge(pixels, width, edge, shadow, density)
            paintFade(pixels, width, fade)
            val h = height.toFloat()
            return PaperAtlas(
                width,
                height,
                pixels,
                density,
                sprites,
                RidgeStrips(
                    edgeU = (edge.x + STRIP_WIDTH / 2f) / width,
                    fadeU = (fade.x + STRIP_WIDTH / 2f) / width,
                    shadowTop = (edge.y + 0.5f) / h,
                    edgeBottom = (edge.y + edge.height - 0.5f) / h,
                    fadeTop = (fade.y + 0.5f) / h,
                    fadeBottom = (fade.y + fade.height - 0.5f) / h,
                    shadowReach = (shadow - 0.5f) / unit,
                    bandDepth = (band - 0.5f) / unit,
                ),
            )
        }

        private fun paintEdge(
            pixels: ByteBuffer,
            stride: Int,
            rect: PackedRect,
            shadow: Int,
            density: Float,
        ) {
            val lit = 0.9f * density.coerceIn(1f, 3f)
            for (row in 0 until rect.height) {
                val depth = row + 0.5f - shadow
                val coverage = (depth + 0.5f).coerceIn(0f, 1f)
                val distance = (-depth / shadow).coerceIn(0f, 1f)
                val cast = 0.60f * (1f - distance) * (1f - distance) * exp(-distance)
                val glint = if (depth > 0f) 0.085f * exp(-(depth / lit) * (depth / lit)) else 0.085f
                putRow(pixels, stride, rect, row, 0f, (0.5f + glint) * coverage, cast, coverage)
            }
        }

        private fun paintFade(
            pixels: ByteBuffer,
            stride: Int,
            rect: PackedRect,
        ) {
            for (row in 0 until rect.height) putRow(pixels, stride, rect, row, row / (rect.height - 1f), 0.5f, 0f, 1f)
        }

        private fun putRow(
            pixels: ByteBuffer,
            stride: Int,
            rect: PackedRect,
            row: Int,
            r: Float,
            g: Float,
            b: Float,
            a: Float,
        ) {
            for (column in 0 until rect.width) {
                val at = ((rect.y + row) * stride + rect.x + column) * 4
                pixels.put(at, (r * 255f).toInt().toByte())
                pixels.put(at + 1, (g * 255f).toInt().toByte())
                pixels.put(at + 2, (b * 255f).toInt().toByte())
                pixels.put(at + 3, (a * 255f).toInt().toByte())
            }
        }
    }
}
