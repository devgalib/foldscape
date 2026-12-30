package app.foldscape

import android.app.Application
import app.foldscape.data.settings.LooksRepository
import app.foldscape.data.settings.SettingsRepository
import app.foldscape.data.weather.DeviceLocation
import app.foldscape.data.weather.WeatherRepository
import app.foldscape.themes.ThemeCatalog
import app.foldscape.wallpaper.StageGraph

/** Owns the objects that live as long as the process. Created lazily: the service may start alone. */
class FoldscapeApp :
    Application(),
    StageGraph.Provider {
    override val stageGraph: StageGraph =
        object : StageGraph {
            override val settings by lazy { SettingsRepository(this@FoldscapeApp) }
            override val looks by lazy { LooksRepository(this@FoldscapeApp) }
            override val weather by lazy { WeatherRepository(this@FoldscapeApp) }
            override val location by lazy { DeviceLocation(this@FoldscapeApp) }
            override val themes by lazy { ThemeCatalog(assets) }
        }
}
