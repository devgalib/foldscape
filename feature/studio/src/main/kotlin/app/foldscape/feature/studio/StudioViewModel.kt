package app.foldscape.feature.studio

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.foldscape.core.model.Look
import app.foldscape.core.model.PaletteChoice
import app.foldscape.core.model.Place
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.engine.theme.ActorSpec
import app.foldscape.engine.theme.ControlSpec
import app.foldscape.engine.theme.ThemeManifest
import app.foldscape.engine.theme.TintSpec
import app.foldscape.wallpaper.StageGraph
import app.foldscape.wallpaper.ThemeSnapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/** What the place search is showing. */
sealed interface PlaceSearch {
    data object Idle : PlaceSearch

    data object Busy : PlaceSearch

    data class Results(
        val places: List<Place>,
    ) : PlaceSearch

    data object Offline : PlaceSearch

    data object NoLocation : PlaceSearch
}

/**
 * Edits [WallpaperSettings] on behalf of the studio.
 *
 * Edits land in memory at once and are written behind. A slider can therefore move at the full
 * frame rate while the disk sees only the latest value.
 */
class StudioViewModel(
    application: Application,
) : AndroidViewModel(application) {
    val graph: StageGraph = (application as StageGraph.Provider).stageGraph
    val themes: List<ThemeManifest> get() = graph.themes.themes

    private val snapshots = ThemeSnapshots(application, graph.themes)
    private val edited = MutableStateFlow<WallpaperSettings?>(null)
    private val searchState = MutableStateFlow<PlaceSearch>(PlaceSearch.Idle)
    private var searchJob: Job? = null
    private var leaving: Job? = null

    /** Null until the stored settings have been read. */
    val settings: StateFlow<WallpaperSettings?> = edited.asStateFlow()
    val search: StateFlow<PlaceSearch> = searchState.asStateFlow()
    val report = graph.weather.report

    /** Kept under a name by the user, newest first. */
    val looks: StateFlow<List<Look>> = graph.looks.looks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            val stored = graph.settings.settings.first()
            edited.value = stored
            edited.filterNotNull().conflate().collect { latest ->
                // The first value is what was just read; writing it back would be wasted work.
                if (latest !== stored) graph.settings.update { latest }
            }
        }
    }

    fun edit(transform: (WallpaperSettings) -> WallpaperSettings) = edited.update { it?.let(transform) }

    /** Stores [value], or forgets the override when it equals the theme's default. */
    fun setControl(
        theme: ThemeManifest,
        actor: ActorSpec,
        control: ControlSpec,
        value: Float,
    ) = edit {
        val key = WallpaperSettings.controlKey(theme.id, actor.id, control.id.key)
        it.copy(controls = if (value == control.default) it.controls - key else it.controls + (key to value))
    }

    /** Repaints one colour of a film. Null brings the original back. */
    fun setColor(
        theme: ThemeManifest,
        actor: ActorSpec,
        tint: TintSpec,
        color: Int?,
    ) = edit {
        val key = WallpaperSettings.controlKey(theme.id, actor.id, tint.id)
        it.copy(colors = if (color == null) it.colors - key else it.colors + (key to color))
    }

    /** The colours a film was drawn in. */
    suspend fun originalColors(file: String): IntArray = withContext(Dispatchers.IO) { graph.themes.film(file).colors }

    fun resetControls(theme: ThemeManifest) = edit { settings -> settings.copy(controls = settings.controls.filterKeys { !it.startsWith("${theme.id}/") }) }

    suspend fun thumbnail(
        theme: ThemeManifest,
        palette: PaletteChoice,
    ): Bitmap = snapshots.thumbnail(WallpaperSettings(themeId = theme.id, palette = palette))

    /** A small picture of the look in [settings]. */
    suspend fun variant(settings: WallpaperSettings): Bitmap = snapshots.variant(settings)

    /** What makes one picture of settings differ from another. */
    fun lookOf(settings: WallpaperSettings): WallpaperSettings = ThemeSnapshots.lookOf(settings)

    fun saveLook(
        name: String,
        settings: WallpaperSettings,
    ) = viewModelScope.launch { graph.looks.add(Look.of(System.currentTimeMillis(), name, settings)) }

    fun applyLook(look: Look) = edit(look::applyTo)

    fun renameLook(
        look: Look,
        name: String,
    ) = viewModelScope.launch { graph.looks.rename(look.id, name) }

    /** @param regretted asks the user, who may want it back */
    fun removeLook(
        look: Look,
        regretted: suspend () -> Boolean,
    ) = viewModelScope.launch {
        graph.looks.remove(look.id)
        if (regretted()) graph.looks.add(look)
    }

    override fun onCleared() = snapshots.close()

    /**
     * The settings screen went out of sight, or came back.
     *
     * The wallpaper lives in the same process and may run for weeks, so what only this screen
     * needs is not kept for long.
     */
    fun setVisible(visible: Boolean) {
        leaving?.cancel()
        leaving =
            if (visible) {
                null
            } else {
                viewModelScope.launch {
                    delay(KEEP_MILLIS)
                    snapshots.trim()
                }
            }
    }

    /** Looks a city up once typing pauses. */
    fun searchPlaces(query: String) {
        searchJob?.cancel()
        if (query.trim().length < 2) {
            searchState.value = PlaceSearch.Idle
            return
        }
        searchJob =
            viewModelScope.launch {
                delay(TYPING_PAUSE_MILLIS)
                searchState.value = PlaceSearch.Busy
                searchState.value =
                    try {
                        PlaceSearch.Results(graph.weather.search(query.trim()))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: IOException) {
                        PlaceSearch.Offline
                    }
            }
    }

    /** @param live also turns live weather on. */
    fun choosePlace(
        place: Place,
        live: Boolean = false,
    ) {
        searchJob?.cancel()
        searchState.value = PlaceSearch.Idle
        edit { it.copy(weather = it.weather.copy(place = place, live = live || it.weather.live)) }
    }

    /** Call after the permission has been granted. */
    fun useDeviceLocation(label: String) {
        searchJob?.cancel()
        searchState.value = PlaceSearch.Busy
        searchJob =
            viewModelScope.launch {
                val place = graph.location.current(label)
                if (place == null) searchState.value = PlaceSearch.NoLocation else choosePlace(place)
            }
    }

    private companion object {
        /** A little longer than the preview keeps its artwork, so that both are cleared away together. */
        const val KEEP_MILLIS = 65_000L
        const val TYPING_PAUSE_MILLIS = 350L
    }
}
