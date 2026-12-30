package app.foldscape.debug

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.util.Log
import app.foldscape.core.model.ClockSettings
import app.foldscape.core.model.Festivity
import app.foldscape.core.model.PaletteChoice
import app.foldscape.core.model.RareMoment
import app.foldscape.core.model.SkyMode
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.core.model.WeatherSettings
import app.foldscape.wallpaper.StageGraph
import app.foldscape.wallpaper.ThemeSnapshots
import java.io.File
import kotlin.concurrent.thread

/**
 * Renders scenes to PNG files from the command line, for reviewing artwork on a real GPU.
 *
 * One picture is described by intent extras. Several are described by one extra, `jobs`, which
 * holds the same names: `first,theme=taj,sky=NIGHT/second,theme=fuji,snow=0.6`.
 *
 * See `tools/snapshot.sh`.
 */
class SnapshotActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val request = intent
        thread(name = "snapshot") {
            try {
                val jobs = request.getStringExtra("jobs")
                if (jobs == null) write(request) else jobs.split('/').forEach { write(parse(it)) }
                Log.i("Snapshot", "finished")
            } catch (error: RuntimeException) {
                Log.e("Snapshot", "render failed", error)
            }
            runOnUiThread(::finish)
        }
    }

    /** Turns one entry of `jobs` into the extras it stands for. */
    private fun parse(job: String): Intent {
        val fields = job.split(',')
        val request = Intent().putExtra("name", fields[0])
        for (field in fields.drop(1)) {
            val (key, value) = field.split('=', limit = 2)
            when (key) {
                "theme", "palette", "sky", "festivity", "backdrop", "moment" -> request.putExtra(key, value)
                "width", "height" -> request.putExtra(key, value.toInt())
                "storm", "clock" -> request.putExtra(key, value.toBoolean())
                else -> request.putExtra(key, value.toFloat())
            }
        }
        return request
    }

    private fun write(request: Intent) {
        val graph = (application as StageGraph.Provider).stageGraph
        // Only the last part, so that no name leads out of the folder.
        val name = File(request.getStringExtra("name") ?: "snapshot").name
        if (name.contains("..")) throw IllegalArgumentException("\"$name\" is not a file name")
        val started = System.nanoTime()
        val bitmap =
            ThemeSnapshots(applicationContext, graph.themes).render(
                settings(request),
                request.getIntExtra("width", 720),
                request.getIntExtra("height", 1612),
                request.getFloatExtra("seconds", 2f),
            )
        val file = File(getExternalFilesDir(null), "$name.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        Log.i("Snapshot", "wrote $file in ${(System.nanoTime() - started) / 1_000_000} ms")
    }

    private fun settings(intent: Intent) =
        WallpaperSettings(
            themeId = intent.getStringExtra("theme") ?: WallpaperSettings.DEFAULT_THEME_ID,
            palette = PaletteChoice.valueOf((intent.getStringExtra("palette") ?: "SUMMER").uppercase()),
            sky = SkyMode.valueOf((intent.getStringExtra("sky") ?: "DAY").uppercase()),
            festivity = Festivity.valueOf((intent.getStringExtra("festivity") ?: "NONE").uppercase()),
            rareMoment = RareMoment.valueOf((intent.getStringExtra("moment") ?: "NONE").uppercase()),
            weather =
                WeatherSettings(
                    clouds = intent.getFloatExtra("clouds", 0.35f),
                    rain = intent.getFloatExtra("rain", 0f),
                    snow = intent.getFloatExtra("snow", 0f),
                    fog = intent.getFloatExtra("fog", 0f),
                    storm = intent.getBooleanExtra("storm", false),
                ),
            clock = ClockSettings(enabled = intent.getBooleanExtra("clock", false), hideOnLockScreen = false),
            colors = intent.getStringExtra("backdrop")?.let { mapOf("duet/couple/backdrop" to it.toInt(16)) }.orEmpty(),
        )
}
