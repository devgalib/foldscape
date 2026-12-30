package app.foldscape.wallpaper

import android.content.Context
import android.opengl.GLES20
import android.os.Build
import app.foldscape.core.astro.SpecialDay
import app.foldscape.core.astro.SpecialDays
import app.foldscape.core.model.Festivity
import app.foldscape.core.model.PaletteChoice
import app.foldscape.core.model.PowerProfile
import app.foldscape.core.model.RareMoment
import app.foldscape.core.model.SkyMode
import app.foldscape.core.model.WallpaperSettings
import app.foldscape.core.model.WeatherReport
import app.foldscape.core.model.WeatherSettings
import app.foldscape.engine.core.Activity
import app.foldscape.engine.core.Ahead
import app.foldscape.engine.core.FrameBudget
import app.foldscape.engine.core.FramePolicy
import app.foldscape.engine.core.Oklch
import app.foldscape.engine.core.approach
import app.foldscape.engine.core.smoothstep
import app.foldscape.engine.gl.FrameRenderer
import app.foldscape.engine.gl.GlTexture
import app.foldscape.engine.gl.OffscreenTarget
import app.foldscape.engine.gl.StillPass
import app.foldscape.engine.paper.art.PaperAtlas
import app.foldscape.engine.paper.film.FilmMesh
import app.foldscape.engine.paper.render.Litter
import app.foldscape.engine.paper.render.PaperRenderer
import app.foldscape.engine.paper.render.SceneFrame
import app.foldscape.engine.paper.scene.PaperScene
import app.foldscape.engine.paper.scene.SceneCompiler
import app.foldscape.engine.paper.scene.SystemArt
import app.foldscape.themes.Season
import app.foldscape.themes.ThemeCatalog
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * Turns settings, weather and time into frames.
 *
 * Lives on the render thread. The `@Volatile` inputs are written by the main thread and picked up
 * by the next frame, so the two never wait for each other.
 */
class StageRenderer(
    context: Context,
    private val catalog: ThemeCatalog,
    private val conditions: DeviceConditions,
    private val now: () -> Long = System::currentTimeMillis,
    /** Bridges the time until a new context has its artwork. */
    private val lastPicture: LastPicture? = null,
    /** How many threads may prepare a scene. More than one only where somebody waits for it. */
    private val workers: Int = 1,
) : FrameRenderer {
    @Volatile
    var settings = WallpaperSettings()

    @Volatile
    var weather: WeatherReport? = null

    /** Home-screen scroll position in 0..1. */
    @Volatile
    var scroll = 0.5f

    /** How much of the launcher's main page is in view, 0..1. */
    @Volatile
    var mainPage = 1f

    /** Leaves the clock out, for pictures that will get another one on top. */
    @Volatile
    var clockHidden = false

    /** How far the phone leans to one side, in -1..1. */
    @Volatile
    var lean = 0f

    @Volatile
    private var unfoldRequested = false

    @Volatile
    private var turnRequested = false

    @Volatile
    private var turned = false

    /** Set when the user has just looked at or changed something. */
    @Volatile
    private var attention = true

    /** Nothing moves and nothing will, until the user does something. */
    @Volatile
    var isResting = false
        private set

    /** Called on the render thread whenever [isResting] changes. */
    var onRest: () -> Unit = {}

    private val materialSeed =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) context.getColor(android.R.color.system_accent1_500) else TEAL

    private val frame = SceneFrame()
    private val sky = SkyDirector(frame.air)
    private val clock = ClockFace(context)

    private var renderer: PaperRenderer? = null
    private var scene: PaperScene? = null
    private var sceneKey: SceneKey? = null
    private var paletteKey: PaletteKey? = null
    private var applied: WallpaperSettings? = null
    private var clockShown = false

    /** Settings that ask for a daily scene, and what they come to today. */
    private var asked: WallpaperSettings? = null
    private var resolved = WallpaperSettings()

    private var width = 1
    private var height = 1
    private var lastFrame = 0L
    private var sinceCheck = Float.MAX_VALUE
    private var travel = 0.0
    private var scrolled = Float.NaN
    private var calm = 0f
    private val pace = Pace()
    private var napping = false
    private var untidy = false
    private var leaning = 0f

    /** The picture that lies over the first live frames, how bright it is, and how much of it is left. */
    private var cover: StillPass? = null
    private var coverLight = 1f
    private var coverLeft = 0f

    private data class SceneKey(
        val theme: String,
        val height: Int,
        val moonDay: Int,
        val lanterns: Boolean,
    )

    private data class PaletteKey(
        val theme: String,
        val choice: PaletteChoice,
        val season: Season,
        val scenery: Int?,
    )

    /** Plays the pop-up opening on the next frame. */
    fun unfold() {
        unfoldRequested = true
    }

    /** The user did something, so the scene deserves its full rate. */
    fun notice() {
        attention = true
    }

    /** Sends up a firework that bursts at the given point, while there is a display. */
    fun launch(
        x: Float,
        y: Float,
    ) {
        renderer?.takeIf { it.display > 0f }?.launch(x, y)
    }

    /** Sweeps the sky to the opposite time of day, or back. */
    fun turnTime() {
        turnRequested = true
    }

    /** Forgets a tap-driven sky, so that the wallpaper tells the truth again. */
    fun resetTime() {
        turned = false
        attention = true
    }

    override fun onFirstLight(
        width: Int,
        height: Int,
    ): Boolean {
        val settings = resolve(this.settings)
        val stamp = stampOf(settings, width, height)
        val found = lastPicture?.find(stamp) ?: return false
        // Yesterday evening must not flash up in the morning, nor noon at night.
        coverLight = if (settings.sky != SkyMode.LIVE || found.stamp.hasLightOf(stamp)) 1f else WRONG_LIGHT
        coverLeft = 1f
        GLES20.glViewport(0, 0, width, height)
        cover = StillPass(found.picture).also { it.draw(1f, coverLight) }
        found.picture.recycle()
        return true
    }

    /** Takes a picture without the clock, unless the last one is still good. */
    override fun onHidden() {
        val renderer = renderer ?: return
        val last = lastPicture ?: return
        if (scene == null || cover != null || turned || frame.unfold < 1f) return
        val stamp = stampOf(applied ?: return, width, height)
        if (!last.isOutdated(stamp)) return
        val pictureWidth = minOf(width, PICTURE_WIDTH)
        val pictureHeight = height * pictureWidth / width
        val clock = frame.clock
        frame.clock = 0f
        frame.dt = 0f
        frame.tick = 0f
        renderer.resize(pictureWidth, pictureHeight)
        val picture = OffscreenTarget.capture(pictureWidth, pictureHeight) { renderer.draw(frame) }
        renderer.resize(width, height)
        frame.clock = clock
        if (picture != null) last.keep(stamp, picture)
    }

    private fun stampOf(
        settings: WallpaperSettings,
        width: Int,
        height: Int,
    ): LastPicture.Stamp {
        val time = local(now())
        // Hash codes of enums differ between processes, those of text do not.
        return LastPicture.Stamp(ThemeSnapshots.lookOf(settings).toString().hashCode(), width, height, time.hour * 60 + time.minute)
    }

    /** Lets the live scene shine through the picture more and more. */
    private fun uncover(
        renderer: PaperRenderer,
        dt: Float,
    ) {
        val still = cover ?: return
        renderer.cover(still, smoothstep(0f, 1f, coverLeft), coverLight)
        // The first frames of a scene are slow. One of them alone must not end the change.
        coverLeft -= minOf(dt, UNCOVER_STEP) / UNCOVER_SECONDS
        if (coverLeft <= 0f) dropCover()
    }

    private fun dropCover() {
        cover?.release()
        cover = null
    }

    override fun onContextCreated() {
        renderer = PaperRenderer()
        sceneKey = null
        paletteKey = null
        clockShown = false
        clock.forget()
    }

    override fun onSurfaceChanged(
        width: Int,
        height: Int,
    ) {
        this.width = width
        this.height = height
        renderer?.resize(width, height)
        sinceCheck = Float.MAX_VALUE
    }

    override fun onContextDestroyed() {
        renderer?.release()
        renderer = null
        dropCover()
        scene = null
    }

    override fun onDrawFrame(frameTimeNanos: Long): Int {
        val renderer = renderer ?: return FramePolicy.ON_DEMAND
        val elapsed = if (lastFrame == 0L) 0f else (frameTimeNanos - lastFrame) / 1e9f
        lastFrame = frameTimeNanos
        // After a pause the scene resumes where it stopped instead of leaping ahead.
        // A film holds its drawings for longer than other scenes hold a frame.
        val dt = elapsed.coerceIn(0f, if (scene?.performer == null) MAX_STEP else MAX_HOLD)
        // The sun moves on while a still scene naps between two minutes.
        val skyTime = if (napping && elapsed <= NAP_SECONDS) elapsed else dt
        sinceCheck += elapsed
        val settings = resolve(this.settings)
        val changed = settings !== applied
        if (turnRequested) {
            turnRequested = false
            turned = !turned
            sinceCheck = Float.MAX_VALUE
        }
        if (changed || sinceCheck >= CHECK_INTERVAL) {
            sinceCheck = 0f
            review(renderer, settings)
        }
        if (changed) attention = true
        animate(settings, dt, skyTime)
        renderer.draw(frame)
        uncover(renderer, dt)
        val fps = paceOf(settings)
        napping = fps == FramePolicy.ON_DEMAND
        if (untidy && (napping || calm > SETTLE_SECONDS)) tidy()
        return fps
    }

    /** Until the next full minute, when a paper clock, the sun or the calendar may have moved on. */
    override val napMillis: Long get() = FramePolicy.untilNextMinute(now())

    /**
     * Collects what baking the artwork left behind, once the user no longer watches closely.
     *
     * A running scene allocates next to nothing, so the system would see no reason to do it for hours.
     */
    private fun tidy() {
        untidy = false
        thread(name = "foldscape-tidy", priority = Thread.MIN_PRIORITY) { Runtime.getRuntime().gc() }
    }

    /** A film is redrawn when its next drawing is due. Whatever else moves in its scene is slow enough for that. */
    private fun paceOf(settings: WallpaperSettings): Int {
        val fps = sceneFps(settings)
        val performer = scene?.performer ?: return fps
        val busy = calm < FILM_ALONE || frame.air.rain > 0.02f || frame.air.snow > 0.02f || renderer?.isSwift == true || renderer?.isLively == true
        val wait = performer.wait() / pace.speed
        return if (pace.isStopped || busy || wait.isInfinite()) fps else FramePolicy.fpsForWait(wait)
    }

    private fun sceneFps(settings: WallpaperSettings): Int {
        val activity = activityOf(settings)
        val resting = activity == Activity.STILL && pace.isStopped
        if (resting != isResting) {
            isResting = resting
            onRest()
        }
        return FramePolicy.targetFps(
            budget = budgetOf(settings.power),
            activity = activity,
            batterySaver = conditions.batterySaver,
            overheating = conditions.overheating,
        )
    }

    /** Draws one still image of the current settings, for thumbnails and tests. */
    fun drawStill(
        width: Int,
        height: Int,
        seconds: Float = 0f,
    ) {
        onContextCreated()
        onSurfaceChanged(width, height)
        val steps = 1 + (seconds / 0.05f).toInt()
        for (i in 0 until steps) onDrawFrame(1_000_000L + i * 50_000_000L)
    }

    /** Repaints a still for other [settings], and keeps all artwork that both have in common. */
    fun redrawStill(settings: WallpaperSettings) {
        this.settings = settings
        sky.settle()
        sinceCheck = Float.MAX_VALUE
        review(requireNotNull(renderer) { "call drawStill first" }, settings)
        unfoldRequested = false
        scene?.performer?.showPoster()
        renderer?.pose()
        onDrawFrame(lastFrame + 50_000_000L)
    }

    /** Replaces the chosen scene by that of the day, if the user wants it. Looks at the date once per check. */
    private fun resolve(wanted: WallpaperSettings): WallpaperSettings {
        if (!wanted.dailyScene) return wanted
        if (wanted !== asked || sinceCheck >= CHECK_INTERVAL) {
            asked = wanted
            val today = catalog.today(wanted, local(now()).toLocalDate())
            if (today != resolved) resolved = today
        }
        return resolved
    }

    private fun local(time: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(time), ZoneId.systemDefault())

    /** What is celebrated now, whether the calendar says so or the user. */
    private fun celebrate(
        settings: WallpaperSettings,
        time: Long,
    ): SpecialDay? =
        when (settings.festivity) {
            Festivity.CALENDAR -> SpecialDays.at(local(time))
            Festivity.EID -> SpecialDay.EID
            Festivity.NEW_YEAR -> SpecialDay.NEW_YEAR
            Festivity.NONE -> null
        }

    /** Work that depends on settings or on the slow passage of time, not on every frame. */
    private fun review(
        renderer: PaperRenderer,
        settings: WallpaperSettings,
    ) {
        val time = now()
        conditions.refresh()
        if (sceneryColor(settings) != null) {
            // Painted in one colour, the scene is a stage set. Nothing outside changes its light.
            sky.aim(settings.copy(sky = SkyMode.DAY, weather = STUDIO_AIR), null, time, turned = false)
        } else {
            sky.aim(setting(settings), weather, time, turned, catalog.theme(settings.themeId))
        }
        val day = celebrate(settings, time)
        renderer.display =
            if (day != SpecialDay.NEW_YEAR) {
                0f
            } else if (SpecialDays.isMidnight(local(time))) {
                MIDNIGHT_DISPLAY
            } else {
                1f
            }
        renderer.shootingStars = settings.shootingStars
        ensureScene(renderer, settings, lanterns = day == SpecialDay.EID)
        ensurePalette(renderer, settings, time)
        if (settings !== applied) {
            scene?.controls?.apply(settings.controls)
            paintFilm(renderer, settings)
        }
        applied = settings
        updateClock(renderer, settings, time)
    }

    /** Whoever asks for a sight by hand gets the hour and the weather that it needs. */
    private fun setting(settings: WallpaperSettings): WallpaperSettings =
        when {
            settings.festivity == Festivity.NEW_YEAR || settings.rareMoment == RareMoment.AURORA || settings.rareMoment == RareMoment.FIREFLIES -> {
                settings.copy(sky = SkyMode.NIGHT, weather = if (settings.festivity == Festivity.NEW_YEAR) settings.weather else CLEAR_AIR)
            }

            settings.rareMoment == RareMoment.RAINBOW -> {
                settings.copy(sky = SkyMode.DAY, weather = AFTER_RAIN)
            }

            else -> {
                settings
            }
        }

    private fun ensureScene(
        renderer: PaperRenderer,
        settings: WallpaperSettings,
        lanterns: Boolean,
    ) {
        val moonDay = if (settings.festivity == Festivity.EID) CRESCENT else (frame.air.moonPhase * MOON_STEPS).toInt()
        val theme = catalog.theme(settings.themeId)
        val key = SceneKey(settings.themeId, height, moonDay, lanterns)
        if (key == sceneKey) return
        val themeChanged = sceneKey?.theme.let { it != null && it != key.theme }
        val film =
            theme.actors
                .firstNotNullOfOrNull { it.film }
                ?.takeIf { workers > 1 }
                ?.let { Ahead { FilmMesh(catalog.film(it.file)) } }
        val art = ThemeCatalog.art.with(listOf(ThemeCatalog.moon((moonDay + 0.5f) / MOON_STEPS)))
        val atlas =
            PaperAtlas.bake(
                cutouts = art.closure(SystemArt.ALL + ThemeCatalog.artOf(theme) + if (key.lanterns) SystemArt.FESTOON else emptyList()),
                requestedDensity = height / PaperAtlas.UNITS,
                maxSize = minOf(GlTexture.maxSize(), MAX_ATLAS),
                workers = workers,
            )
        val compiled = SceneCompiler(theme, art, atlas, catalog::film).compile()
        compiled.controls.apply(settings.controls)
        renderer.setScene(compiled, film?.get())
        scene = compiled
        untidy = true
        sceneKey = key
        paintFilm(renderer, settings)
        if (themeChanged) unfold()
    }

    private fun paintFilm(
        renderer: PaperRenderer,
        settings: WallpaperSettings,
    ) {
        val performer = scene?.performer ?: return
        renderer.setFilmColors(performer.colors { chosen(settings, performer.id, it) })
    }

    private fun chosen(
        settings: WallpaperSettings,
        actor: String,
        tint: String,
    ): Int? = settings.colors[WallpaperSettings.controlKey(settings.themeId, actor, tint)]

    /** The one colour that the user wants the whole scene in, if any. */
    private fun sceneryColor(settings: WallpaperSettings): Int? =
        catalog.theme(settings.themeId).actors.firstNotNullOfOrNull { actor ->
            actor.film
                ?.tints
                ?.firstOrNull { it.color == null }
                ?.let { chosen(settings, actor.id, it.id) }
        }

    private fun ensurePalette(
        renderer: PaperRenderer,
        settings: WallpaperSettings,
        time: Long,
    ) {
        val season = sky.seasonUnder(SkyDirector.season(time, settings.weather.place))
        val scenery = sceneryColor(settings)
        val key = PaletteKey(settings.themeId, settings.palette, season, scenery)
        if (key == paletteKey) return
        paletteKey = key
        val palette = catalog.palette(catalog.theme(settings.themeId), settings.palette, season, materialSeed)
        renderer.setPalette(if (scenery == null) palette else catalog.toned(palette, scenery))
        renderer.darkClock = scenery != null && Oklch.from(scenery).lightness > PALE
        // Leaves are quick. Next to a film they would be the only thing that asks for more frames.
        val airborne = if (scene?.performer == null) settings.palette else PaletteChoice.KRAFT
        renderer.litter =
            when (airborne) {
                PaletteChoice.SPRING -> {
                    Litter.PETALS
                }

                PaletteChoice.AUTUMN -> {
                    Litter.LEAVES
                }

                PaletteChoice.SEASONAL -> {
                    when (season) {
                        Season.SPRING -> Litter.PETALS
                        Season.AUTUMN -> Litter.LEAVES
                        else -> Litter.NONE
                    }
                }

                else -> {
                    Litter.NONE
                }
            }
    }

    private fun updateClock(
        renderer: PaperRenderer,
        settings: WallpaperSettings,
        time: Long,
    ) {
        val wanted = settings.clock.enabled && !(settings.clock.hideOnLockScreen && conditions.locked)
        if (wanted) {
            clock.update(settings.clock, time, width, height)?.let {
                renderer.setClock(it, ClockFace.ID, settings.clock.position)
            }
        } else if (clockShown) {
            renderer.setClock(null, ClockFace.ID, 0f)
            clock.forget()
        }
        clockShown = wanted
    }

    private fun animate(
        settings: WallpaperSettings,
        dt: Float,
        skyTime: Float,
    ) {
        if (unfoldRequested) {
            unfoldRequested = false
            // Behind a picture of the finished scene there is nothing to unfold.
            if (cover == null) frame.unfold = 0f
        }
        frame.unfold = minOf(1f, frame.unfold + dt / UNFOLD_SECONDS)
        if (attention) pace.wake()
        pace.advance(dt, mayRest = settings.motion.rest && renderer?.isLively != true && renderer?.isSwift != true)
        val speed = settings.motion.speed * pace.speed
        // A film keeps the rhythm it was drawn in. Its own speed control is the only thing that changes it.
        frame.dt = if (scene?.performer == null) dt * speed else dt * pace.speed
        frame.tick = if (speed == 0f) 0f else dt
        frame.grain = settings.paper.grain
        frame.shadow = settings.paper.shadow
        sky.advance(skyTime)

        travel += frame.dt * settings.motion.drift * DRIFT_SPEED
        val target = scroll * settings.motion.parallax * SCROLL_REACH
        scrolled = if (scrolled.isNaN()) target else approach(scrolled, target, 0.06f, dt)
        val leanTarget = lean * settings.motion.tilt * LEAN_REACH
        leaning = approach(leaning, leanTarget, 0.11f, dt)
        frame.camera = travel + scrolled + leaning
        frame.clock = if (frame.clock.isNaN()) clockTarget(settings) else approach(frame.clock, clockTarget(settings), 0.05f, dt)
        // A hand that turns the phone deserves smooth motion. One that merely trembles does not.
        val company = attention || abs(leanTarget - leaning) > LEAN_NOTICED
        calm = if (company) 0f else calm + dt
        if (company) pace.wake()
        attention = false
    }

    /** The clock belongs to the main page. On all others it would lie under the icons. */
    private fun clockTarget(settings: WallpaperSettings): Float =
        when {
            clockHidden -> 0f
            settings.clock.mainPageOnly && !conditions.locked -> mainPage
            else -> 1f
        }

    private fun activityOf(settings: WallpaperSettings): Activity {
        val scrolling = abs(scrolled - scroll * settings.motion.parallax * SCROLL_REACH) > 0.0006f || abs(frame.clock - clockTarget(settings)) > 0.004f
        return when {
            frame.unfold < 1f || scrolling || sky.isSweeping || cover != null -> {
                calm = 0f
                // A thunderstorm would keep the scene awake for ever.
                if (!sky.isFlashing || scrolling || frame.unfold < 1f) pace.wake()
                Activity.INTERACTIVE
            }

            // A shooting star gets the full rate for its one second, and nothing afterwards.
            renderer?.isSwift == true -> {
                Activity.INTERACTIVE
            }

            settings.motion.speed == 0f || pace.isStopped -> {
                Activity.STILL
            }

            // Rain is quick enough to look choppy at the lower rate.
            calm > SETTLE_SECONDS && frame.air.rain < 0.02f && renderer?.isLively != true -> {
                Activity.SETTLED
            }

            else -> {
                Activity.AMBIENT
            }
        }
    }

    private fun budgetOf(profile: PowerProfile) =
        when (profile) {
            PowerProfile.SAVER -> FrameBudget.SAVER
            PowerProfile.BALANCED -> FrameBudget.BALANCED
            PowerProfile.SMOOTH -> FrameBudget.SMOOTH
        }

    private companion object {
        val STUDIO_AIR = WeatherSettings(clouds = 0.5f)
        const val TEAL = 0xFF2F7F86.toInt()
        val CLEAR_AIR = WeatherSettings(clouds = 0.2f)
        val AFTER_RAIN = WeatherSettings(clouds = 0.52f)
        const val PALE = 0.8f
        const val UNCOVER_SECONDS = 0.6f
        const val UNCOVER_STEP = 0.04f

        /** Brightness of a stored picture that was taken at quite another hour. */
        const val WRONG_LIGHT = 0.35f

        /** Enough for most phones, and a quarter of the memory on the largest. */
        const val PICTURE_WIDTH = 720

        /** Seconds after the last touch from when a film alone sets the pace. */
        const val FILM_ALONE = 1.2f
        const val NAP_SECONDS = 61f
        const val MAX_STEP = 0.1f
        const val MAX_HOLD = 1f
        const val CHECK_INTERVAL = 1f
        const val SETTLE_SECONDS = 6f
        const val MAX_ATLAS = 2048

        /** The moon is re-cut this many times per lunar month, slightly more than once a day. */
        const val MOON_STEPS = 32

        /** A slender waxing moon, a few days old. */
        const val CRESCENT = 3
        const val MIDNIGHT_DISPLAY = 2.6f
        const val UNFOLD_SECONDS = 1.35f
        const val DRIFT_SPEED = 0.022f
        const val SCROLL_REACH = 0.55f
        const val LEAN_REACH = 0.085f
        const val LEAN_NOTICED = 0.007f
    }
}
