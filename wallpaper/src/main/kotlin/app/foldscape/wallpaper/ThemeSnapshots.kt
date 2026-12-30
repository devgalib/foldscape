package app.foldscape.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import app.foldscape.core.model.Festivity
import app.foldscape.core.model.PaletteChoice
import app.foldscape.core.model.RareMoment
import app.foldscape.core.model.SkyMode
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.engine.gl.OffscreenTarget
import app.foldscape.themes.ThemeCatalog
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors

/** Pictures of themes, painted by the real engine so they can never go out of date. */
class ThemeSnapshots(
    private val context: Context,
    private val catalog: ThemeCatalog,
) {
    // OpenGL contexts belong to a thread, so all pictures are painted on this one, in turn.
    private val painter = Executors.newSingleThreadExecutor { Thread(it, "thumbnails").apply { priority = Thread.MIN_PRIORITY } }
    private val dispatcher = painter.asCoroutineDispatcher()
    private var easel: Easel? = null

    private val cache =
        object : LruCache<WallpaperSettings, Bitmap>(CACHE_BYTES) {
            override fun sizeOf(
                key: WallpaperSettings,
                value: Bitmap,
            ) = value.allocationByteCount
        }

    /** A small portrait picture of a theme in daylight, for choosing between scenes. */
    suspend fun thumbnail(settings: WallpaperSettings): Bitmap {
        val key =
            WallpaperSettings(
                themeId = settings.themeId,
                palette = settings.palette,
                sky = SkyMode.DAY,
                festivity = Festivity.NONE,
                rareMoment = RareMoment.NONE,
            )
        return picture(key) { load(key) ?: paint(key).also { store(key, it) } }
    }

    /**
     * A picture of the look in [settings].
     *
     * Variants of one scene share its artwork, so each costs only a frame.
     */
    suspend fun variant(settings: WallpaperSettings): Bitmap {
        val key = lookOf(settings)
        // Half the memory, and paper grain hides the coarser colours.
        return picture(key) { paint(key).copy(Bitmap.Config.RGB_565, false) }
    }

    /** Frees everything that can be painted or read again. */
    fun trim() {
        cache.evictAll()
        painter.execute {
            putAway()
            // Pictures live outside the Java heap, where they press nobody to collect them.
            Runtime.getRuntime().gc()
        }
    }

    /** Frees the GPU. The instance cannot be used afterwards. */
    fun close() {
        painter.execute(::putAway)
        painter.shutdown()
    }

    private fun putAway() {
        easel?.close()
        easel = null
    }

    private suspend fun picture(
        key: WallpaperSettings,
        make: () -> Bitmap,
    ): Bitmap = cache[key] ?: withContext(dispatcher) { cache[key] ?: make().also { cache.put(key, it) } }

    private fun paint(settings: WallpaperSettings): Bitmap = (easel ?: Easel().also { easel = it }).paint(settings)

    /** One context and one engine, kept between pictures. */
    private inner class Easel : AutoCloseable {
        private val session = OffscreenTarget.Session(WIDTH, HEIGHT)
        private val stage = StageRenderer(context, catalog, IdealConditions)
        private var started = false

        fun paint(settings: WallpaperSettings): Bitmap =
            session.picture {
                if (started) {
                    stage.redrawStill(settings)
                } else {
                    started = true
                    stage.settings = settings
                    stage.drawStill(WIDTH, HEIGHT)
                    stage.redrawStill(settings)
                }
            }

        override fun close() {
            stage.onContextDestroyed()
            session.close()
        }
    }

    // Colours that depend on the date or the system theme are never written to disk.
    private fun fileFor(key: WallpaperSettings): File? =
        if (key.palette == PaletteChoice.SEASONAL || key.palette == PaletteChoice.MATERIAL) {
            null
        } else {
            // A new build may bring new artwork, so pictures belong to one installation.
            val build = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
            File(context.cacheDir, "scenes/$build-${key.themeId}-${key.palette}.webp")
        }

    private fun load(key: WallpaperSettings): Bitmap? = fileFor(key)?.takeIf(File::exists)?.let { BitmapFactory.decodeFile(it.path) }

    private fun store(
        key: WallpaperSettings,
        picture: Bitmap,
    ) {
        val file = fileFor(key) ?: return
        val folder = file.parentFile ?: return
        folder.mkdirs()
        folder.listFiles()?.filterNot { it.name.startsWith(file.name.substringBefore('-')) }?.forEach(File::delete)
        try {
            @Suppress("DEPRECATION") // The replacement needs API 30.
            file.outputStream().use { picture.compress(Bitmap.CompressFormat.WEBP, 90, it) }
        } catch (_: IOException) {
            // Without the file it is simply painted again next time.
            file.delete()
        }
    }

    /** Renders [settings] at any size after the scene has run for [seconds]. Blocks. */
    fun render(
        settings: WallpaperSettings,
        width: Int,
        height: Int,
        seconds: Float = 0f,
    ): Bitmap =
        OffscreenTarget.render(width, height) {
            StageRenderer(context, catalog, IdealConditions)
                .also { it.settings = settings }
                .drawStill(width, height, seconds)
        }

    companion object {
        /** Only what can be seen in a small still picture. Two settings that look alike share one. */
        fun lookOf(settings: WallpaperSettings): WallpaperSettings {
            val own = "${settings.themeId}/"
            return WallpaperSettings(
                themeId = settings.themeId,
                palette = settings.palette,
                sky = settings.sky,
                weather = settings.weather.copy(live = false),
                festivity = if (settings.festivity == Festivity.CALENDAR) Festivity.NONE else settings.festivity,
                rareMoment = if (settings.rareMoment == RareMoment.NATURE) RareMoment.NONE else settings.rareMoment,
                controls = settings.controls.filterKeys { it.startsWith(own) },
                colors = settings.colors.filterKeys { it.startsWith(own) },
            )
        }

        private const val WIDTH = 360
        private const val HEIGHT = 540
        private const val CACHE_BYTES = 24 * 1024 * 1024
    }
}
