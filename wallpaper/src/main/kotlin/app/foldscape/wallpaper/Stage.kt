package app.foldscape.wallpaper

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import app.foldscape.core.model.Place
import app.foldscape.core.model.PowerProfile
import app.foldscape.engine.core.FramePolicy
import app.foldscape.engine.gl.RenderLoop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * One running scene on one surface.
 *
 * The wallpaper service and the in-app preview both host a stage, so what the user sees while
 * adjusting settings is the real thing. Call from the main thread.
 */
class Stage(
    context: Context,
    private val graph: StageGraph,
    private val conditions: DeviceConditions,
    lastPicture: LastPicture? = null,
) {
    private val display =
        context.applicationContext.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)

    @Volatile
    private var refreshRate = display?.refreshRate ?: 60f
    private val renderer = StageRenderer(context.applicationContext, graph.themes, conditions, lastPicture = lastPicture, workers = WORKERS)
    private val loop = RenderLoop("foldscape-render", renderer, { refreshRate }, FramePolicy::delayMillis)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val tilt = TiltSensor(context.applicationContext, display) { renderer.lean = it }
    private var weatherJob: Job? = null

    /** Where live weather is wanted, or null when it is off. */
    private var livePlace: Place? = null
    private var visible = false

    /** A surface that waits for the settings. Without them the wrong scene would be prepared first. */
    private var waiting: (() -> Unit)? = null
    private var settled = false

    init {
        renderer.onRest = { scope.launch { updateTilt() } }
        scope.launch {
            graph.settings.settings.collect {
                renderer.settings = it
                settled = true
                waiting?.invoke()
                waiting = null
                updateTilt()
                loop.requestFrame()
            }
        }
        scope.launch {
            graph.settings.settings
                .map { it.weather.place.takeIf { _ -> it.weather.live } }
                .distinctUntilChanged()
                .collect { place ->
                    // A request for the previous place is of no use any more.
                    weatherJob?.cancel()
                    livePlace = place
                    refreshWeather()
                }
        }
        scope.launch {
            graph.weather.report.collect {
                renderer.weather = it
                loop.requestFrame()
            }
        }
    }

    fun setSurface(
        surface: Surface,
        width: Int,
        height: Int,
    ) {
        if (settled) loop.setSurface(surface, width, height) else waiting = { loop.setSurface(surface, width, height) }
    }

    fun clearSurface() {
        waiting = null
        loop.clearSurface()
    }

    fun setVisible(value: Boolean) {
        visible = value
        if (value) {
            refreshRate = display?.refreshRate ?: 60f
            renderer.resetTime()
            refreshWeather()
        }
        updateTilt()
        loop.setVisible(value)
    }

    /** @param mainPage how much of the launcher's main page is in view, 0..1 */
    fun setScroll(
        offset: Float,
        mainPage: Float = 1f,
    ) {
        if (renderer.scroll == offset && renderer.mainPage == mainPage) return
        renderer.scroll = offset
        renderer.mainPage = mainPage
        loop.requestFrame()
    }

    /** Takes the paper clock out of the preview for a while, or brings it back. */
    fun showClock(shown: Boolean) {
        renderer.clockHidden = !shown
        loop.requestFrame()
    }

    /** The screen just came on. */
    fun onWake() {
        if (renderer.settings.motion.unfoldOnWake) renderer.unfold()
        loop.requestFrame()
    }

    /** The user tapped empty wallpaper, at a point given in 0..1 from the lower left. */
    fun onTap(
        x: Float,
        y: Float,
    ) {
        // The display belongs to the render thread.
        loop.post { renderer.launch(x, y) }
        renderer.notice()
        if (renderer.settings.motion.tapToTurnTime) renderer.turnTime()
        loop.requestFrame()
    }

    fun release() {
        tilt.stop()
        scope.cancel()
        loop.release()
    }

    /** The sensor runs only while somebody can see what it does, and never when power is short. */
    private fun updateTilt() {
        val settings = renderer.settings
        val wanted = settings.motion.tilt > 0f && settings.motion.speed > 0f && settings.power != PowerProfile.SAVER
        if (visible && wanted && !conditions.batterySaver && !renderer.isResting) tilt.start() else tilt.stop()
    }

    private fun refreshWeather() {
        val place = livePlace
        if (!visible || place == null || weatherJob?.isActive == true) return
        weatherJob = scope.launch { graph.weather.refreshIfStale(place) }
    }

    private companion object {
        /** Leaves half of the processor to whatever else is starting at the same moment. */
        val WORKERS = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4)
    }
}
