package app.foldscape.feature.studio

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import android.view.SurfaceView
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.coroutines.resume

/** Turns what the preview shows into an ordinary picture. Needs no permission on any version of Android. */
internal object Pictures {
    private const val QUALITY = 96
    const val TYPE = "image/jpeg"

    /** Whether pictures can go straight to the gallery. Before Android 10 the user chooses a file instead. */
    val hasGallery: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    /** Copies the frame that is on [surface] right now, at full size. Null when there is none yet. */
    suspend fun capture(surface: SurfaceView): Bitmap? {
        val frame = surface.holder.surfaceFrame
        if (!surface.holder.surface.isValid || frame.isEmpty) return null
        val picture = Bitmap.createBitmap(frame.width(), frame.height(), Bitmap.Config.ARGB_8888)
        return suspendCancellableCoroutine { result ->
            try {
                PixelCopy.request(surface, picture, { code -> result.resume(picture.takeIf { code == PixelCopy.SUCCESS }) }, Handler(Looper.getMainLooper()))
            } catch (_: IllegalArgumentException) {
                // The surface went away between the check and the call.
                result.resume(null)
            }
        }
    }

    fun fileName(scene: String): String {
        val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now())
        return "Foldscape-${scene.filter(Char::isLetterOrDigit)}-$stamp.jpg"
    }

    /** Adds [picture] to the album "Foldscape". */
    @RequiresApi(Build.VERSION_CODES.Q)
    suspend fun saveToGallery(
        context: Context,
        picture: Bitmap,
        name: String,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val entry =
                ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, TYPE)
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Foldscape")
                    // Hidden from other apps until it is complete.
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            val place = resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), entry) ?: return@withContext false
            if (write(context, picture, place)) {
                resolver.update(place, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null) > 0
            } else {
                resolver.delete(place, null, null)
                false
            }
        }

    /** Writes [picture] to a document that the user has chosen. */
    suspend fun saveTo(
        context: Context,
        picture: Bitmap,
        place: Uri,
    ): Boolean = withContext(Dispatchers.IO) { write(context, picture, place) }

    private fun write(
        context: Context,
        picture: Bitmap,
        place: Uri,
    ): Boolean =
        try {
            context.contentResolver.openOutputStream(place)?.use { encode(picture, it) } == true
        } catch (_: IOException) {
            false
        }

    private fun encode(
        picture: Bitmap,
        output: OutputStream,
    ): Boolean = picture.compress(Bitmap.CompressFormat.JPEG, QUALITY, output)

    /** An intent that offers [picture] to other apps, or null when it could not be written. */
    suspend fun share(
        context: Context,
        picture: Bitmap,
        name: String,
    ): Intent? =
        withContext(Dispatchers.IO) {
            // Only the latest one is kept.
            val folder = File(context.cacheDir, "pictures").apply { deleteRecursively() }
            val file = File(folder, name)
            val written =
                try {
                    folder.mkdirs() && file.outputStream().use { encode(picture, it) }
                } catch (_: IOException) {
                    false
                }
            if (!written) return@withContext null
            val place = FileProvider.getUriForFile(context, "${context.packageName}.pictures", file)
            val send =
                Intent(Intent.ACTION_SEND)
                    .setType(TYPE)
                    .putExtra(Intent.EXTRA_STREAM, place)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // Lets the share sheet show the picture itself.
            send.clipData = android.content.ClipData.newRawUri(null, place)
            Intent.createChooser(send, null)
        }

    /** Puts [picture] on the lock screen and leaves the home screen alone. */
    suspend fun useOnLockScreen(
        context: Context,
        picture: Bitmap,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val manager = WallpaperManager.getInstance(context)
            try {
                manager.isSetWallpaperAllowed && manager.setBitmap(picture, null, true, WallpaperManager.FLAG_LOCK) != 0
            } catch (_: IOException) {
                false
            } catch (_: SecurityException) {
                false
            }
        }
}
