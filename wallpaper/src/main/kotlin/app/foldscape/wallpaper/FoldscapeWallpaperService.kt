package app.foldscape.wallpaper

import android.app.WallpaperManager
import android.os.Bundle
import android.os.PowerManager
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import android.view.View
import java.io.File

/** Hosts a [Stage] behind the launcher and, where the system allows it, the lock screen. */
class FoldscapeWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = StageEngine()

    private inner class StageEngine : Engine() {
        private val graph = (applicationContext as StageGraph.Provider).stageGraph
        private val stage =
            Stage(
                context = this@FoldscapeWallpaperService,
                graph = graph,
                conditions = SystemConditions(this@FoldscapeWallpaperService),
                lastPicture = LastPicture(File(noBackupFilesDir, "last")),
            )
        private val power = getSystemService(PowerManager::class.java)
        private val pages = HomePages()
        private var screenWasOff = true

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            // Taps arrive through onCommand. Raw touch events would only wake the process.
            setTouchEventsEnabled(false)
            setOffsetNotificationsEnabled(true)
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder,
            format: Int,
            width: Int,
            height: Int,
        ) = stage.setSurface(holder.surface, width, height)

        override fun onSurfaceDestroyed(holder: SurfaceHolder) = stage.clearSurface()

        override fun onVisibilityChanged(visible: Boolean) {
            if (!visible) {
                screenWasOff = !power.isInteractive
            } else if (screenWasOff) {
                screenWasOff = false
                stage.onWake()
            }
            stage.setVisible(visible)
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int,
        ) {
            val rightToLeft = resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
            stage.setScroll(xOffset, pages.mainPageShare(xOffset, xOffsetStep, rightToLeft))
        }

        override fun onCommand(
            action: String?,
            x: Int,
            y: Int,
            z: Int,
            extras: Bundle?,
            resultRequested: Boolean,
        ): Bundle? {
            if (action == WallpaperManager.COMMAND_TAP) surfaceHolder.surfaceFrame.let { stage.onTap(x / it.width().toFloat(), 1f - y / it.height().toFloat()) }
            return null
        }

        override fun onDestroy() {
            stage.release()
            super.onDestroy()
        }
    }
}
