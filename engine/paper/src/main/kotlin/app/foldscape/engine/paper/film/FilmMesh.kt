package app.foldscape.engine.paper.film

import app.foldscape.engine.gl.GlBuffer
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * All drawings of a [Film] cut into triangles.
 *
 * This is the slow part of showing a film. It needs no GL context, so it can be done ahead on any thread.
 */
class FilmMesh(
    film: Film,
) {
    internal val firstVertex = IntArray(film.drawings.size)
    internal val firstIndex = IntArray(film.drawings.size + 1)
    private var vertices: ByteBuffer?
    private var order: ByteBuffer?

    init {
        val points = film.drawings.sumOf { drawing -> drawing.sumOf { it.outline.size / 2 } }
        val mesh = ByteBuffer.allocateDirect(points * 2 * STRIDE).order(ByteOrder.nativeOrder())
        // Each point gives one triangle at most, and each edge two for the rim.
        val order = ByteBuffer.allocateDirect(points * 9 * 2).order(ByteOrder.nativeOrder())
        film.drawings.forEachIndexed { index, drawing ->
            firstVertex[index] = mesh.position() / STRIDE
            firstIndex[index] = order.position() / 2
            var base = 0
            for (shape in drawing) base += add(shape, base, mesh, order)
            check(base <= 0xFFFF) { "drawing $index is too detailed" }
        }
        firstIndex[film.drawings.size] = order.position() / 2
        mesh.flip()
        order.flip()
        vertices = mesh
        this.order = order
    }

    /** Moves the shapes to the GPU, which works once. The copy in system memory is let go. */
    fun upload(
        points: GlBuffer,
        triangles: GlBuffer,
    ) {
        val mesh = checkNotNull(vertices) { "this film has been uploaded before" }
        val order = checkNotNull(order)
        points.uploadStatic(mesh.limit(), mesh)
        triangles.uploadStatic(order.limit(), order)
        vertices = null
        this.order = null
    }

    private fun add(
        shape: FilmShape,
        base: Int,
        mesh: ByteBuffer,
        order: ByteBuffer,
    ): Int {
        if (Tessellator.isTiny(shape.outline)) return 0
        val outline = if (Tessellator.area(shape.outline) < 0f) Tessellator.reversed(shape.outline) else shape.outline
        val normals = Tessellator.normals(outline)
        val n = outline.size / 2
        for (i in 0 until n) {
            for (side in 0..1) {
                mesh.putShort((outline[i * 2] * SUBPIXELS).toInt().toShort())
                mesh.putShort((outline[i * 2 + 1] * SUBPIXELS).toInt().toShort())
                mesh.put((normals[i * 2] * NORMAL_SCALE).toInt().coerceIn(-127, 127).toByte())
                mesh.put((normals[i * 2 + 1] * NORMAL_SCALE).toInt().coerceIn(-127, 127).toByte())
                mesh.put(shape.color.toByte())
                mesh.put(side.toByte())
            }
        }
        for (corner in Tessellator.triangles(outline)) order.putShort((base + corner * 2).toShort())
        for (i in 0 until n) {
            val a = base + i * 2
            val b = base + (i + 1) % n * 2
            for (corner in intArrayOf(a, a + 1, b, b, a + 1, b + 1)) order.putShort(corner.toShort())
        }
        return n * 2
    }

    internal companion object {
        const val STRIDE = 8
        private const val SUBPIXELS = 16f
        private const val NORMAL_SCALE = 60f
    }
}
