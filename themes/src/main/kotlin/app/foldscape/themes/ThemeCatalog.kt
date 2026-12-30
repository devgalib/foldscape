package app.foldscape.themes

import android.content.res.AssetManager
import app.foldscape.core.model.PaletteChoice
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.engine.paper.Palette
import app.foldscape.engine.paper.art.ArtLibrary
import app.foldscape.engine.paper.art.Cutout
import app.foldscape.engine.paper.film.Film
import app.foldscape.engine.theme.ActorSpec
import app.foldscape.engine.theme.PropSpec
import app.foldscape.engine.theme.ScatterSpec
import app.foldscape.engine.theme.ThemeManifest
import app.foldscape.engine.theme.ThemeParser
import app.foldscape.themes.art.AegeanArt
import app.foldscape.themes.art.AlpineArt
import app.foldscape.themes.art.Botany
import app.foldscape.themes.art.BuildingArt
import app.foldscape.themes.art.FestivalArt
import app.foldscape.themes.art.Geology
import app.foldscape.themes.art.GulfArt
import app.foldscape.themes.art.JapanArt
import app.foldscape.themes.art.LifeArt
import app.foldscape.themes.art.MughalArt
import app.foldscape.themes.art.SkyArt
import app.foldscape.themes.art.TravellerArt
import app.foldscape.themes.art.WeatherArt
import java.time.LocalDate

/** All bundled themes. A theme is one JSON file in `assets/themes`; the file name is its id. */
class ThemeCatalog(
    private val assets: AssetManager,
) {
    /** Manifests in display order, parsed on first use. */
    val themes: List<ThemeManifest> by lazy { ORDER.map(::read) }

    /** The requested theme, or the first one if it no longer exists. */
    fun theme(id: String): ThemeManifest = themes.firstOrNull { it.id == id } ?: themes.first()

    /** [settings] with the scene that belongs to [date], if a new one is wanted every day. */
    fun today(
        settings: WallpaperSettings,
        date: LocalDate,
    ): WallpaperSettings = if (settings.dailyScene) settings.copy(themeId = DailyScene.of(ORDER, date.toEpochDay())) else settings

    fun palette(
        theme: ThemeManifest,
        choice: PaletteChoice,
        season: Season,
        materialSeed: Int,
    ): Palette = Palettes.resolve(theme.palette, choice, season, materialSeed)

    /** [palette] with everything in shades of [color], as if the whole scene were cut from one stack of paper. */
    fun toned(
        palette: Palette,
        color: Int,
    ): Palette = Palettes.toned(palette, color)

    private val films = HashMap<String, Film>()

    /** A traced animation. Drawings never change, so one copy serves the wallpaper, the preview and the pictures. */
    fun film(file: String): Film = synchronized(films) { films.getOrPut(file) { Film.read(assets.open("themes/$file")) } }

    private fun read(id: String): ThemeManifest = assets.open("themes/$id.json").bufferedReader().use { ThemeParser.parse(it.readText()) }

    companion object {
        internal val ORDER = listOf("valley", "harbor", "canyon", "alps", "fuji", "santorini", "taj", "duet")

        /** Paths are immutable and shared, so one library serves every engine in the process. */
        val art: ArtLibrary by lazy {
            ArtLibrary(
                SkyArt.all + WeatherArt.all + Botany.all + Geology.all + BuildingArt.all + TravellerArt.all + LifeArt.all +
                    AlpineArt.all + JapanArt.all + AegeanArt.all + MughalArt.all + GulfArt.all + FestivalArt.all,
            )
        }

        /** The moon as it looks at [phase], to replace the full moon in [art]. */
        fun moon(phase: Float): Cutout = SkyArt.moon(phase)

        /** Ids of all artwork that [theme] mentions. */
        fun artOf(theme: ThemeManifest): Set<String> =
            buildSet {
                for (layer in theme.layers) {
                    for (item in layer.items) {
                        when (item) {
                            is PropSpec -> add(item.art)
                            is ScatterSpec -> addAll(item.art)
                            else -> Unit
                        }
                    }
                }
                theme.actors.flatMapTo(this, ActorSpec::art)
            }
    }
}
