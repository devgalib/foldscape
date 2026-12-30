package app.foldscape.wallpaper

import app.foldscape.data.settings.LooksRepository
import app.foldscape.data.settings.SettingsRepository
import app.foldscape.data.weather.DeviceLocation
import app.foldscape.data.weather.WeatherRepository
import app.foldscape.themes.ThemeCatalog

/**
 * What a [Stage] needs from the rest of the app.
 *
 * The `Application` implements [Provider]. The graph is five long-lived objects, so it is wired
 * by hand: a dependency-injection framework would add more code than it removes.
 */
interface StageGraph {
    val settings: SettingsRepository
    val looks: LooksRepository
    val weather: WeatherRepository
    val location: DeviceLocation
    val themes: ThemeCatalog

    interface Provider {
        val stageGraph: StageGraph
    }
}
