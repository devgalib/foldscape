package app.foldscape.feature.studio

import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import app.foldscape.wallpaper.FoldscapeWallpaperService

/** Hands over to the system's own live wallpaper screen: apps may not set one silently. */
internal object WallpaperPicker {
    fun isActive(context: Context): Boolean {
        val active = WallpaperManager.getInstance(context).wallpaperInfo?.component
        return active == component(context)
    }

    /** @return false when this device has no live wallpaper support at all. */
    fun open(context: Context): Boolean {
        val direct =
            Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component(context))
        // Some vendors removed the direct preview but kept the list.
        return sequenceOf(direct, Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)).any { intent ->
            try {
                context.startActivity(intent)
                true
            } catch (_: ActivityNotFoundException) {
                false
            } catch (_: SecurityException) {
                false
            }
        }
    }

    private fun component(context: Context) = ComponentName(context, FoldscapeWallpaperService::class.java)
}
