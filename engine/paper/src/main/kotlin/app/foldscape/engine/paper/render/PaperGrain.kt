package app.foldscape.engine.paper.render

import app.foldscape.engine.core.SeededRandom
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Synthesises a seamless tile of cotton-paper texture: fine tooth, soft mottling, stray fibres. */
internal object PaperGrain {
    const val SIZE = 256
    private const val MASK = SIZE - 1

    /** Screen pixels per tile. Grain keeps a constant physical size once pixels get very small. */
    fun texelsFor(density: Float): Float = SIZE * max(1f, density / 1.6f)

    fun create(): ByteBuffer {
        val random = SeededRandom(7)
        val field = FloatArray(SIZE * SIZE)
        addNoise(field, random, cells = 128, strength = 0.30f)
        addNoise(field, random, cells = 64, strength = 0.16f)
        addNoise(field, random, cells = 8, strength = 0.10f)
        for (i in field.indices) field[i] += (random.nextFloat() - 0.5f) * 0.16f
        repeat(420) { addFibre(field, random) }

        val tile = ByteBuffer.allocateDirect(field.size).order(ByteOrder.nativeOrder())
        // Keep the mean at mid-grey so that grain never brightens or darkens a colour overall.
        val mean = field.average().toFloat()
        for (value in field) tile.put(((0.5f + value - mean) * 255f).toInt().coerceIn(0, 255).toByte())
        tile.flip()
        return tile
    }

    /** Bilinear value noise on a wrapping lattice. */
    private fun addNoise(
        field: FloatArray,
        random: SeededRandom,
        cells: Int,
        strength: Float,
    ) {
        val lattice = FloatArray(cells * cells) { random.nextFloat() - 0.5f }
        val step = SIZE / cells
        for (y in 0 until SIZE) {
            val cy = y / step
            val fy = (y % step) / step.toFloat()
            val row = cy * cells
            val nextRow = (cy + 1) % cells * cells
            for (x in 0 until SIZE) {
                val cx = x / step
                val next = (cx + 1) % cells
                val fx = (x % step) / step.toFloat()
                val top = lattice[row + cx] + (lattice[row + next] - lattice[row + cx]) * fx
                val bottom = lattice[nextRow + cx] + (lattice[nextRow + next] - lattice[nextRow + cx]) * fx
                field[y * SIZE + x] += (top + (bottom - top) * fy) * strength
            }
        }
    }

    private fun addFibre(
        field: FloatArray,
        random: SeededRandom,
    ) {
        var x = random.nextFloat() * SIZE
        var y = random.nextFloat() * SIZE
        var angle = random.nextFloat() * 6.2832f
        val bend = random.range(-0.06f, 0.06f)
        val tint = random.range(-0.10f, 0.12f)
        repeat(8 + random.index(22)) {
            field[(y.toInt() and MASK) * SIZE + (x.toInt() and MASK)] += tint
            x += cos(angle)
            y += sin(angle)
            angle += bend
        }
    }
}
