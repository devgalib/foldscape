package app.foldscape.data.weather

import app.foldscape.core.model.Place
import app.foldscape.core.model.WeatherReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Client for [Open-Meteo](https://open-meteo.com), which needs neither an account nor an API key.
 *
 * Plain `HttpURLConnection` is enough for two small GET requests and keeps the app lean.
 */
internal class OpenMeteoClient {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun current(place: Place): WeatherReport {
        // One decimal is about 11 km: right for weather, and useless for finding someone.
        val latitude = String.format(Locale.ROOT, "%.1f", place.latitude)
        val longitude = String.format(Locale.ROOT, "%.1f", place.longitude)
        val body =
            get(
                "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude" +
                    "&current=temperature_2m,precipitation,cloud_cover,weather_code,wind_speed_10m",
            )
        val now = json.decodeFromString<ForecastResponse>(body).current
        return WeatherMapper.report(place, now.temperature, now.precipitation, now.cloudCover, now.code, now.windSpeed)
    }

    suspend fun search(query: String): List<Place> {
        val name = URLEncoder.encode(query, "UTF-8")
        val language = Locale.getDefault().language
        val body = get("https://geocoding-api.open-meteo.com/v1/search?count=8&language=$language&name=$name")
        return json.decodeFromString<GeocodingResponse>(body).results.map {
            val label = listOfNotNull(it.name, it.region, it.country).distinct().joinToString(", ")
            Place(label, it.latitude, it.longitude)
        }
    }

    private suspend fun get(url: String): String =
        withContext(Dispatchers.IO) {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = TIMEOUT_MILLIS
                connection.readTimeout = TIMEOUT_MILLIS
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    throw IOException("weather service answered ${connection.responseCode}")
                }
                connection.inputStream.use { it.readBytes().decodeToString() }
            } finally {
                connection.disconnect()
            }
        }

    @Serializable
    private class ForecastResponse(
        val current: Current,
    )

    @Serializable
    private class Current(
        @SerialName("temperature_2m") val temperature: Float,
        val precipitation: Float,
        @SerialName("cloud_cover") val cloudCover: Float,
        @SerialName("weather_code") val code: Int,
        @SerialName("wind_speed_10m") val windSpeed: Float,
    )

    @Serializable
    private class GeocodingResponse(
        val results: List<Result> = emptyList(),
    )

    @Serializable
    private class Result(
        val name: String,
        val latitude: Double,
        val longitude: Double,
        val country: String? = null,
        @SerialName("admin1") val region: String? = null,
    )

    private companion object {
        const val TIMEOUT_MILLIS = 10_000
    }
}
