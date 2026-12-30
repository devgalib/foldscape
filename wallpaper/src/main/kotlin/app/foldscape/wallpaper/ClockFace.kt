package app.foldscape.wallpaper

import android.content.Context
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.text.format.DateFormat
import app.foldscape.core.model.ClockSettings
import app.foldscape.core.model.ClockStyle
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.art.Cutout
import app.foldscape.engine.paper.art.PaperAtlas
import app.foldscape.engine.paper.art.cutout
import java.util.Date
import java.util.Locale

/** Cuts the current time out of paper, using the same baker as the scenery. */
class ClockFace(
    private val context: Context,
) {
    private var shown: Key? = null

    private data class Key(
        val time: String,
        val date: String?,
        val settings: ClockSettings,
        val width: Int,
        val height: Int,
    )

    /**
     * Bakes a new face when the minute or the design changed.
     *
     * @return null when the face on screen is still right
     */
    fun update(
        settings: ClockSettings,
        now: Long,
        width: Int,
        height: Int,
    ): PaperAtlas? {
        val date = Date(now)
        val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"
        val dateText =
            if (settings.showDate) {
                DateFormat.format(DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEdMMM"), date).toString()
            } else {
                null
            }
        val key = Key(DateFormat.format(pattern, date).toString(), dateText, settings, width, height)
        if (key == shown) return null
        shown = key
        val density = height / PaperAtlas.UNITS
        return PaperAtlas.bake(listOf(face(key)), density, maxSize = 2048)
    }

    fun forget() {
        shown = null
    }

    private fun face(key: Key): Cutout {
        val room = PaperAtlas.UNITS * key.width / key.height
        val time = paint(key.settings.style, bold = true)
        time.textSize = 100f
        // Sized by width, so that "11:11" and "20:48" fill the same space on any screen shape.
        val wanted = minOf(room * 0.62f, 340f) * key.settings.scale
        time.textSize *= minOf(wanted, room * 0.9f) / time.measureText("00:00")
        val small = paint(key.settings.style, bold = false).apply { textSize = time.textSize * 0.21f }
        return cutout(ID, Ink.CLOCK, Ink.CLOCK, lift = 0.8f) {
            sheet { addText(key.time, time, 0f, time.textSize * 0.36f) }
            key.date?.let { date -> sheet { addText(date, small, 0f, time.textSize * 0.36f + small.textSize * 1.75f) } }
        }
    }

    private fun Path.addText(
        text: String,
        paint: Paint,
        x: Float,
        baseline: Float,
    ) {
        val glyphs = Path()
        paint.getTextPath(text, 0, text.length, x, baseline, glyphs)
        addPath(glyphs)
    }

    private fun paint(
        style: ClockStyle,
        bold: Boolean,
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface =
            when (style) {
                ClockStyle.ROUNDED -> {
                    context.resources.getFont(if (bold) R.font.comfortaa_bold else R.font.comfortaa_medium)
                }

                ClockStyle.LIGHT -> {
                    Typeface.create("sans-serif-light", Typeface.NORMAL)
                }

                ClockStyle.SERIF -> {
                    Typeface.create(Typeface.SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
                }

                ClockStyle.CONDENSED -> {
                    Typeface.create("sans-serif-condensed", Typeface.BOLD)
                }
            }
    }

    companion object {
        const val ID = "clock"
    }
}
