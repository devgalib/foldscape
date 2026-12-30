package app.foldscape.engine.paper.art

import android.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Closed polygon through `x0, y0, x1, y1, ...`. */
fun Path.polygon(vararg points: Float) {
    moveTo(points[0], points[1])
    for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1])
    close()
}

/** Open line through `x0, y0, x1, y1, ...`. */
fun Path.line(vararg points: Float) {
    moveTo(points[0], points[1])
    for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1])
}

fun Path.box(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    radius: Float = 0f,
) = addRoundRect(left, top, right, bottom, radius, radius, Path.Direction.CW)

fun Path.disc(
    x: Float,
    y: Float,
    radius: Float,
) = addCircle(x, y, radius, Path.Direction.CW)

/**
 * Smooth closed curve through the given points (Catmull-Rom).
 *
 * Most organic shapes are drawn with this: a few points on the outline give the slightly uneven
 * line of something cut by hand.
 */
fun Path.blob(vararg points: Float) {
    val count = points.size / 2

    fun x(i: Int) = points[Math.floorMod(i, count) * 2]

    fun y(i: Int) = points[Math.floorMod(i, count) * 2 + 1]
    moveTo(x(0), y(0))
    for (i in 0 until count) {
        cubicTo(
            x(i) + (x(i + 1) - x(i - 1)) / 6f,
            y(i) + (y(i + 1) - y(i - 1)) / 6f,
            x(i + 1) - (x(i + 2) - x(i)) / 6f,
            y(i + 1) - (y(i + 2) - y(i)) / 6f,
            x(i + 1),
            y(i + 1),
        )
    }
    close()
}

/** Star, gear or flower outline alternating between two radii. */
fun Path.star(
    points: Int,
    outer: Float,
    inner: Float,
    x: Float = 0f,
    y: Float = 0f,
) {
    for (i in 0 until points * 2) {
        val radius = if (i % 2 == 0) outer else inner
        val angle = PI * i / points - PI / 2
        val px = x + radius * cos(angle).toFloat()
        val py = y + radius * sin(angle).toFloat()
        if (i == 0) moveTo(px, py) else lineTo(px, py)
    }
    close()
}
