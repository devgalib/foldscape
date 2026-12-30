package app.foldscape.core.model

import kotlinx.serialization.Serializable

/** One observation, normalised so that rendering code never deals with provider units. */
@Serializable
data class WeatherReport(
    /** Epoch milliseconds at which this report was fetched. */
    val fetchedAt: Long,
    val latitude: Double,
    val longitude: Double,
    val temperatureCelsius: Float,
    /** Each intensity is in 0..1. */
    val clouds: Float,
    val rain: Float,
    val snow: Float,
    val fog: Float,
    val wind: Float,
    val storm: Boolean,
)
