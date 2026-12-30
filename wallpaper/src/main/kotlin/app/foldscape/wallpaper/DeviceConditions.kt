package app.foldscape.wallpaper

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.PowerManager

/** Device state that limits how much work the wallpaper should do, polled about once a second. */
interface DeviceConditions {
    val batterySaver: Boolean
    val overheating: Boolean
    val locked: Boolean

    fun refresh()
}

class SystemConditions(
    context: Context,
) : DeviceConditions {
    private val power = context.getSystemService(PowerManager::class.java)
    private val keyguard = context.getSystemService(KeyguardManager::class.java)

    override var batterySaver = false
        private set
    override var overheating = false
        private set
    override var locked = false
        private set

    override fun refresh() {
        batterySaver = power.isPowerSaveMode
        overheating =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            power.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE
        locked = keyguard.isKeyguardLocked
    }
}

/** Fixed conditions for previews and thumbnails. */
object IdealConditions : DeviceConditions {
    override val batterySaver = false
    override val overheating = false
    override val locked = false

    override fun refresh() = Unit
}
