package app.foldscape.engine.core

/** A placed rectangle, in pixels. */
class PackedRect(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
)

/**
 * Shelf packing: tallest first, left to right, then a new row.
 *
 * Artwork heights cluster tightly, so this wastes little space and stays trivially predictable.
 */
object ShelfPacker {
    /**
     * Places every `(width, height)` pair inside [atlasWidth] x [atlasHeight].
     *
     * @return rectangles in input order, or null when they do not all fit.
     */
    fun pack(
        sizes: List<Pair<Int, Int>>,
        atlasWidth: Int,
        atlasHeight: Int,
        gap: Int = 2,
    ): List<PackedRect>? {
        val placed = arrayOfNulls<PackedRect>(sizes.size)
        var x = gap
        var y = gap
        var shelfHeight = 0
        for (index in sizes.indices.sortedByDescending { sizes[it].second }) {
            val (width, height) = sizes[index]
            if (width + 2 * gap > atlasWidth) return null
            if (x + width + gap > atlasWidth) {
                x = gap
                y += shelfHeight + gap
                shelfHeight = 0
            }
            if (y + height + gap > atlasHeight) return null
            placed[index] = PackedRect(x, y, width, height)
            x += width + gap
            shelfHeight = maxOf(shelfHeight, height)
        }
        return placed.map { requireNotNull(it) }
    }
}
