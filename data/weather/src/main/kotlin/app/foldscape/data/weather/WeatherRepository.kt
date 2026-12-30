package app.foldscape.data.weather

import android.content.Context
import android.util.Log
import app.foldscape.core.model.Place
import app.foldscape.core.model.WeatherReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import kotlin.math.abs

/**
 * The latest weather, refreshed only when someone is looking.
 *
 * There is no periodic job. The wallpaper asks for a refresh when it becomes visible, and
 * nothing happens unless the report is older than [MAX_AGE_MILLIS]. A phone in a pocket makes
 * no requests, and battery optimisation cannot stop an update, because none runs in the
 * background.
 */
class WeatherRepository(
    context: Context,
) {
    private val client = OpenMeteoClient()
    private val cache = File(context.applicationContext.cacheDir, "weather.json")
    private val mutex = Mutex()
    private val latest = MutableStateFlow<WeatherReport?>(null)
    private var lastFailure = 0L
    private var restored = false

    val report: StateFlow<WeatherReport?> = latest.asStateFlow()

    /** Fetches the weather for [place] unless a recent report is already known. */
    suspend fun refreshIfStale(place: Place) =
        mutex.withLock {
            if (!restored) {
                restored = true
                latest.value = withContext(Dispatchers.IO) { restore() }
            }
            val now = System.currentTimeMillis()
            val known = latest.value
            if (known != null && isFor(known, place) && now - known.fetchedAt < MAX_AGE_MILLIS) return@withLock
            if (now - lastFailure < RETRY_MILLIS) return@withLock
            try {
                val fresh = client.current(place)
                latest.value = fresh
                withContext(Dispatchers.IO) { cache.writeText(Json.encodeToString(fresh)) }
            } catch (error: IOException) {
                lastFailure = now
                Log.i(TAG, "weather refresh failed, keeping the previous report", error)
            } catch (error: SerializationException) {
                lastFailure = now
                Log.w(TAG, "weather service changed its format", error)
            }
        }

    /** @throws IOException when offline */
    suspend fun search(query: String): List<Place> = if (query.length < 2) emptyList() else client.search(query)

    private fun isFor(
        report: WeatherReport,
        place: Place,
    ) = abs(report.latitude - place.latitude) < 0.1 && abs(report.longitude - place.longitude) < 0.1

    private fun restore(): WeatherReport? =
        try {
            if (cache.exists()) Json.decodeFromString<WeatherReport>(cache.readText()) else null
        } catch (error: IOException) {
            null
        } catch (error: SerializationException) {
            null
        }

    private companion object {
        const val TAG = "WeatherRepository"
        const val MAX_AGE_MILLIS = 45 * 60_000L
        const val RETRY_MILLIS = 60_000L
    }
}
