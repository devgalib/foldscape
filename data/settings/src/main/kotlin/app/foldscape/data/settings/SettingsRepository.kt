package app.foldscape.data.settings

import android.content.Context
import android.util.Log
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import app.foldscape.core.model.WallpaperSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Reads and writes [WallpaperSettings]. Create exactly one per process. */
class SettingsRepository(
    context: Context,
) {
    private val store: DataStore<WallpaperSettings> =
        DataStoreFactory.create(
            serializer = SettingsSerializer,
            // A damaged file costs the user their tweaks, never the wallpaper.
            corruptionHandler = ReplaceFileCorruptionHandler { WallpaperSettings() },
            produceFile = { context.applicationContext.dataStoreFile("settings.json") },
        )

    val settings: Flow<WallpaperSettings> =
        store.data.catch { error ->
            if (error !is IOException) throw error
            Log.w("SettingsRepository", "settings are unreadable, using defaults", error)
            emit(WallpaperSettings())
        }

    suspend fun update(transform: (WallpaperSettings) -> WallpaperSettings) {
        store.updateData { transform(it) }
    }
}

private object SettingsSerializer : Serializer<WallpaperSettings> {
    // Unknown keys are expected after a downgrade; unknown enum values fall back to defaults.
    private val json =
        Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

    override val defaultValue = WallpaperSettings()

    override suspend fun readFrom(input: InputStream): WallpaperSettings =
        try {
            json.decodeFromString(input.readBytes().decodeToString())
        } catch (error: SerializationException) {
            throw CorruptionException("not a settings file", error)
        }

    override suspend fun writeTo(
        t: WallpaperSettings,
        output: OutputStream,
    ) = output.write(json.encodeToString(t).encodeToByteArray())
}
