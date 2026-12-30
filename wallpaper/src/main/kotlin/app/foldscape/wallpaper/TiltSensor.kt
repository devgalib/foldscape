package app.foldscape.wallpaper

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Display
import android.view.Surface
import app.foldscape.engine.core.approach

/**
 * Tells how far the phone leans to one side.
 *
 * Gravity alone is enough for that, and the accelerometer behind it is the cheapest sensor of a
 * phone. It is read slowly, and only between [start] and [stop].
 */
internal class TiltSensor(
    context: Context,
    private val display: Display?,
    private val onLean: (Float) -> Unit,
) : SensorEventListener {
    private val manager = context.getSystemService(SensorManager::class.java)
    private val sensor = manager.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val lean = Lean()
    private var running = false

    fun start() {
        if (running || sensor == null) return
        lean.reset()
        running = manager.registerListener(this, sensor, PERIOD_MICROS)
    }

    fun stop() {
        if (!running) return
        running = false
        manager.unregisterListener(this)
        onLean(0f)
    }

    override fun onSensorChanged(event: SensorEvent) {
        // The sensor keeps the axes of the device, whichever way up the picture is.
        val across =
            when (display?.rotation) {
                Surface.ROTATION_90 -> -event.values[1]
                Surface.ROTATION_180 -> -event.values[0]
                Surface.ROTATION_270 -> event.values[1]
                else -> event.values[0]
            }
        onLean(lean.update(across, event.timestamp))
    }

    override fun onAccuracyChanged(
        sensor: Sensor,
        accuracy: Int,
    ) = Unit

    private companion object {
        const val PERIOD_MICROS = 66_667
    }
}

/**
 * Turns gravity across the screen into a lean of -1..1.
 *
 * It measures against how the phone has been held for the last few seconds. Reading in bed
 * therefore does not push the scenery to one side for good.
 */
internal class Lean {
    private var rest = Float.NaN
    private var last = 0L

    fun reset() {
        rest = Float.NaN
    }

    /** @param across gravity along the width of the screen, in m/s² */
    fun update(
        across: Float,
        nanos: Long,
    ): Float {
        if (rest.isNaN()) rest = across else rest = approach(rest, across, HALF_LIFE, ((nanos - last) / 1e9f).coerceIn(0f, 1f))
        last = nanos
        return ((across - rest) / FULL).coerceIn(-1f, 1f)
    }

    private companion object {
        /** About 27 degrees. */
        const val FULL = 4.5f
        const val HALF_LIFE = 5f
    }
}
