package app.foldscape.wallpaper

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.IOException
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * Remembers how the wallpaper looked when it was last seen.
 *
 * Android ends the process whenever it needs the memory, and then expects the wallpaper back at
 * once. Preparing a scene takes about a second, in which the home screen would be black. This
 * picture is there within a moment.
 */
class LastPicture(
    private val folder: File,
) {
    /**
     * What a stored picture shows.
     *
     * @param look identifies scene and settings, the same in every process
     * @param minute of the day, which decides on the light
     */
    data class Stamp(
        val look: Int,
        val width: Int,
        val height: Int,
        val minute: Int,
    ) {
        fun fits(other: Stamp): Boolean = look == other.look && width == other.width && height == other.height

        /** Whether the sun has hardly moved between the two, no matter how many days lie between them. */
        fun hasLightOf(
            other: Stamp,
            tolerance: Int = LIGHT_MINUTES,
        ): Boolean {
            val apart = abs(minute - other.minute)
            return minOf(apart, DAY_MINUTES - apart) <= tolerance
        }

        fun toName(): String = "$look,$width,$height,$minute$SUFFIX"

        companion object {
            fun of(name: String): Stamp? {
                val parts =
                    name
                        .takeIf { it.endsWith(SUFFIX) }
                        ?.removeSuffix(SUFFIX)
                        ?.split(',')
                        ?.map { it.toIntOrNull() ?: return null }
                return parts?.takeIf { it.size == 4 }?.let { Stamp(it[0], it[1], it[2], it[3]) }
            }
        }
    }

    class Found(
        val picture: Bitmap,
        val stamp: Stamp,
    )

    private var stored: Stamp? = null
    private var searched = false

    /** The stored picture, if it shows what [wanted] asks for. The hour may differ. */
    fun find(wanted: Stamp): Found? {
        val stamp = newest()?.takeIf(wanted::fits) ?: return null
        return BitmapFactory.decodeFile(File(folder, stamp.toName()).path)?.let { Found(it, stamp) }
    }

    /** Whether a picture for [stamp] would say anything new. */
    fun isOutdated(stamp: Stamp): Boolean = newest()?.let { it.fits(stamp) && it.hasLightOf(stamp, FRESH_MINUTES) } != true

    /** Stores [picture] in place of the previous one, in the background. */
    fun keep(
        stamp: Stamp,
        picture: Bitmap,
    ) {
        stored = stamp
        searched = true
        thread(name = "foldscape-picture", priority = Thread.MIN_PRIORITY) { write(stamp, picture) }
    }

    private fun newest(): Stamp? {
        if (!searched) {
            searched = true
            stored = folder.list()?.firstNotNullOfOrNull(Stamp::of)
        }
        return stored
    }

    @Synchronized
    private fun write(
        stamp: Stamp,
        picture: Bitmap,
    ) {
        folder.mkdirs()
        val draft = File(folder, "draft")
        try {
            draft.outputStream().use { picture.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
            // The process may end at any moment, so the old picture goes only when the new one is complete.
            val file = File(folder, stamp.toName())
            if (draft.renameTo(file)) folder.listFiles()?.filter { it != file }?.forEach(File::delete)
        } catch (_: IOException) {
            // No room. The next start is simply less smooth.
            draft.delete()
        } finally {
            picture.recycle()
        }
    }

    private companion object {
        const val SUFFIX = ".jpg"
        const val QUALITY = 88
        const val DAY_MINUTES = 24 * 60
        const val LIGHT_MINUTES = 60
        const val FRESH_MINUTES = 20
    }
}
