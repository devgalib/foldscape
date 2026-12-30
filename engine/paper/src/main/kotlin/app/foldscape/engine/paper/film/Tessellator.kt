package app.foldscape.engine.paper.film

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Cuts closed outlines into triangles by clipping ears. */
internal object Tessellator {
    /** Twice the signed area. Positive outlines run clockwise on screen, where y points down. */
    fun area(outline: FloatArray): Float {
        var sum = 0f
        val n = outline.size / 2
        for (i in 0 until n) {
            val j = (i + 1) % n
            sum += outline[i * 2] * outline[j * 2 + 1] - outline[j * 2] * outline[i * 2 + 1]
        }
        return sum
    }

    /** Indices of the points of each triangle, three at a time. The outline must be positive. */
    fun triangles(p: FloatArray): IntArray {
        val n = p.size / 2
        if (n < 3) return IntArray(0)
        val out = IntArray((n - 2) * 3)
        var used = 0
        val before = IntArray(n) { (it + n - 1) % n }
        val after = IntArray(n) { (it + 1) % n }
        var left = n
        var ear = 0
        var misses = 0
        while (left > 3) {
            val a = before[ear]
            val c = after[ear]
            // Traced outlines may touch themselves. When no clean ear is left, any will do.
            if (misses > left || isEar(p, a, ear, c, after)) {
                out[used++] = a
                out[used++] = ear
                out[used++] = c
                after[a] = c
                before[c] = a
                left--
                misses = 0
                // Skipping one avoids long thin fans.
                ear = after[c]
            } else {
                misses++
                ear = c
            }
        }
        out[used++] = before[ear]
        out[used++] = ear
        out[used] = after[ear]
        return out
    }

    private fun isEar(
        p: FloatArray,
        a: Int,
        b: Int,
        c: Int,
        after: IntArray,
    ): Boolean {
        val ax = p[a * 2]
        val ay = p[a * 2 + 1]
        val bx = p[b * 2]
        val by = p[b * 2 + 1]
        val cx = p[c * 2]
        val cy = p[c * 2 + 1]
        val turn = cross(ax, ay, bx, by, cx, cy)
        if (turn < 0f) return false
        if (turn == 0f) return true
        val minX = min(ax, min(bx, cx))
        val maxX = max(ax, max(bx, cx))
        val minY = min(ay, min(by, cy))
        val maxY = max(ay, max(by, cy))
        var i = after[c]
        while (i != a) {
            val x = p[i * 2]
            val y = p[i * 2 + 1]
            if (x in minX..maxX && y in minY..maxY &&
                cross(ax, ay, bx, by, x, y) >= 0f && cross(bx, by, cx, cy, x, y) >= 0f && cross(cx, cy, ax, ay, x, y) >= 0f &&
                !(x == ax && y == ay) && !(x == bx && y == by) && !(x == cx && y == cy)
            ) {
                return false
            }
            i = after[i]
        }
        return true
    }

    private fun cross(
        ax: Float,
        ay: Float,
        bx: Float,
        by: Float,
        x: Float,
        y: Float,
    ) = (bx - ax) * (y - ay) - (by - ay) * (x - ax)

    /** Outward unit normals at each point, lengthened at corners so that edges stay parallel. */
    fun normals(p: FloatArray): FloatArray {
        val n = p.size / 2
        val out = FloatArray(p.size)
        for (i in 0 until n) {
            val a = (i + n - 1) % n
            val c = (i + 1) % n
            var ux = p[i * 2 + 1] - p[a * 2 + 1]
            var uy = p[a * 2] - p[i * 2]
            var vx = p[c * 2 + 1] - p[i * 2 + 1]
            var vy = p[i * 2] - p[c * 2]
            val u = sqrt(ux * ux + uy * uy).coerceAtLeast(1e-6f)
            val v = sqrt(vx * vx + vy * vy).coerceAtLeast(1e-6f)
            ux /= u
            uy /= u
            vx /= v
            vy /= v
            val mx = (ux + vx) / 2f
            val my = (uy + vy) / 2f
            val length = (mx * mx + my * my).coerceAtLeast(0.3f)
            out[i * 2] = mx / length
            out[i * 2 + 1] = my / length
        }
        return out
    }

    fun isTiny(outline: FloatArray) = outline.size < 6 || abs(area(outline)) < 0.5f

    fun reversed(p: FloatArray): FloatArray {
        val n = p.size / 2
        return FloatArray(p.size) { p[(n - 1 - it / 2) * 2 + it % 2] }
    }
}
