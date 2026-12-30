package app.foldscape.engine.paper.film

import java.io.DataInputStream
import java.io.InputStream

/** One flat area of a drawing. Later shapes of a drawing cover earlier ones. */
class FilmShape(
    /** Index into [Film.colors]. */
    val color: Int,
    /** Closed outline as x, y pairs in film pixels, y pointing down. */
    val outline: FloatArray,
)

/**
 * A hand-drawn animation, kept as outlines.
 *
 * Cloth that is redrawn for every pose cannot be imitated with jointed pieces, so a film stores
 * each drawing in full. Outlines are small, stay sharp at any size and need no video decoder.
 * Files are written by `tools/trace_animation.py`.
 */
class Film(
    /** Ticks per second of [holds]. */
    val rate: Int,
    /** Packed RGB. The first one is the background. */
    val colors: IntArray,
    val width: Int,
    val height: Int,
    /** The part of the frame that the figures use at any time. They always reach its lower edge. */
    val left: Int,
    val top: Int,
    val right: Int,
    /** Drawing shown at each step of the timeline, and for how many ticks. */
    val order: IntArray,
    val holds: IntArray,
    val drawings: List<List<FilmShape>>,
) {
    companion object {
        private const val VERSION = 1
        private const val MAGIC = "FLIP"

        fun read(input: InputStream): Film =
            DataInputStream(input.buffered()).use { data ->
                val magic = String(CharArray(4) { data.readUnsignedByte().toChar() })
                require(magic == MAGIC && data.readUnsignedByte() == VERSION) { "not a film of version $VERSION" }
                val rate = data.readUnsignedByte()
                val colors =
                    IntArray(data.readUnsignedByte()) { (data.readUnsignedByte() shl 16) or (data.readUnsignedByte() shl 8) or data.readUnsignedByte() }
                val (width, height, left, top, right) = List(5) { data.readUnsignedShort() }
                val steps = data.readUnsignedShort()
                val order = IntArray(steps)
                val holds = IntArray(steps)
                for (i in 0 until steps) {
                    order[i] = data.readUnsignedShort()
                    holds[i] = data.readUnsignedByte()
                }
                val drawings = List(data.readUnsignedShort()) { List(data.readUnsignedShort()) { readShape(data) } }
                require(order.all { it in drawings.indices } && holds.all { it > 0 }) { "the timeline does not fit the drawings" }
                Film(rate, colors, width, height, left, top, right, order, holds, drawings)
            }

        private fun readShape(data: DataInputStream): FilmShape {
            val color = data.readUnsignedByte()
            val points = data.readUnsignedShort()
            val outline = FloatArray(points * 2)
            var x = data.readShort().toInt()
            var y = data.readShort().toInt()
            for (i in 0 until points) {
                if (i > 0) {
                    x += data.readByte()
                    y += data.readByte()
                }
                outline[i * 2] = x / 4f
                outline[i * 2 + 1] = y / 4f
            }
            return FilmShape(color, outline)
        }
    }
}
