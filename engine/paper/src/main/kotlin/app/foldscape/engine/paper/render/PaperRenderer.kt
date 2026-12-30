package app.foldscape.engine.paper.render

import android.opengl.GLES20
import app.foldscape.engine.core.Ahead
import app.foldscape.engine.core.Atmosphere
import app.foldscape.engine.core.TAU
import app.foldscape.engine.core.clamp01
import app.foldscape.engine.core.easeOutBack
import app.foldscape.engine.core.lerp
import app.foldscape.engine.core.smoothstep
import app.foldscape.engine.core.wrap
import app.foldscape.engine.gl.GlBuffer
import app.foldscape.engine.gl.GlProgram
import app.foldscape.engine.gl.GlTexture
import app.foldscape.engine.gl.StillPass
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.Palette
import app.foldscape.engine.paper.actor.ActorFrame
import app.foldscape.engine.paper.art.PaperAtlas
import app.foldscape.engine.paper.art.Sprite
import app.foldscape.engine.paper.film.FilmMesh
import app.foldscape.engine.paper.film.FilmReel
import app.foldscape.engine.paper.scene.PaperLayer
import app.foldscape.engine.paper.scene.PaperScene
import app.foldscape.engine.paper.scene.Pose
import app.foldscape.engine.paper.scene.SystemArt
import app.foldscape.engine.paper.scene.WetBand
import app.foldscape.engine.paper.sky.Fireworks
import app.foldscape.engine.paper.sky.Meteors
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.floor
import kotlin.math.sin

/** What falls from the sky besides weather. */
enum class Litter { NONE, LEAVES, PETALS }

/**
 * Draws a [PaperScene] with OpenGL ES 2.0.
 *
 * A frame is about twenty draw calls. Scenery sits in one immutable vertex buffer, actors are
 * collected into one small streamed buffer, and nothing is allocated. All methods need a
 * current GL context.
 */
class PaperRenderer {
    // Computed while this thread waits for the shader compiler.
    private var grainTexels: Ahead<ByteBuffer>? = Ahead(PaperGrain::create)
    private val paper = PaperProgram()
    private val sky = SkyProgram()
    private val fall = ParticleProgram(Shaders.FALL_VERTEX)
    private val stars = ParticleProgram(Shaders.STAR_VERTEX)
    private val surface = ParticleProgram(Shaders.SURFACE_VERTEX)
    private val sparks = FireworksPass()
    private val fireworks = Fireworks()

    // Made when they are first needed, which may be never.
    private var rainbow: WonderPass? = null
    private var aurora: WonderPass? = null
    private var fireflies: ParticleProgram? = null
    private val meteors = Meteors()
    private val particles = Particles()
    private val grain = GlTexture.tile(PaperGrain.SIZE, requireNotNull(grainTexels).get())
    private val indices = GlBuffer.indices()
    private val skyQuad = GlBuffer.vertices()
    private val staticMesh = GlBuffer.vertices()
    private val streamed = GlBuffer.vertices()

    private var scene: PaperScene? = null
    private var reel: FilmReel? = null
    private var atlasTexture: GlTexture? = null
    private var clock: Sprite? = null
    private var clockTexture: GlTexture? = null
    private var clockHeight = 0f
    private var actorQuads = QuadBuffer(1, 1f, 1f)
    private var actorRanges = IntArray(0)
    private var layerOffsets = FloatArray(0)

    /** End of the last range in the streamed buffer, which holds whatever hangs from the upper edge. */
    private var festoonEnd = 0

    private val table = InkTable()
    private val place = Affine()
    private val finish = Finish()
    private val pose = Pose()
    private var actorFrame: ActorFrame? = null

    /** How many vertex attributes are switched on now. */
    private var attributes = 0

    private var width = 1
    private var height = 1
    private var aspect = 1f
    private var palette: Palette? = null

    // Phases advance by dt and wrap, so they keep full precision however long the phone runs.
    private var windPhase = 0f
    private var swellPhase = 0f
    private var rainTime = 0f
    private var slowTime = 0f
    private var twinkle = 0f
    private var curtains = 0f
    private var cloudDrift = 0.0
    private var lastCamera = Double.NaN

    var litter = Litter.NONE

    /** Dark writing instead of light, for a scene in very pale colours. */
    var darkClock = false

    /** How strong a firework display is, or 0 for none. It starts after dark. */
    var display = 0f

    /** Whether shooting stars cross a clear night. */
    var shootingStars = true

    /** Something is in the air that deserves the ambient frame rate, even when nobody touches the screen. */
    var isLively = false
        private set

    /** Something crosses the sky faster than a low frame rate can show. */
    var isSwift = false
        private set

    init {
        grainTexels = null
        uploadIndices()
        val corners = floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f)
        val quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer()
        quad.put(corners).flip()
        skyQuad.uploadStatic(32, quad)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_DITHER)
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    }

    fun resize(
        width: Int,
        height: Int,
    ) {
        this.width = width
        this.height = height
        aspect = width / height.toFloat()
        GLES20.glViewport(0, 0, width, height)
    }

    /**
     * Uploads a compiled scene, which can be done once, and drops the previous one.
     *
     * @param film the drawings of its performer, if they have been prepared ahead
     */
    fun setScene(
        next: PaperScene,
        film: FilmMesh? = null,
    ) {
        atlasTexture?.release()
        atlasTexture = next.atlas.upload()
        staticMesh.uploadStatic(next.mesh.sizeInBytes, next.mesh.toNative())
        next.mesh.drop()
        val texels = PaperGrain.texelsFor(next.atlas.density)
        actorQuads = QuadBuffer(192, next.atlas.width / texels, next.atlas.height / texels)
        actorRanges = IntArray(next.layers.size + 2)
        layerOffsets = FloatArray(next.layers.size)
        reel?.release()
        reel = next.performer?.let { FilmReel(it.film, film ?: FilmMesh(it.film)) }
        scene = next
        table.invalidate()
    }

    /** Repaints the film of the current scene, if it has one. */
    fun setFilmColors(colors: IntArray) {
        reel?.paint(colors)
    }

    fun setPalette(next: Palette) {
        palette = next
    }

    /** Shows a baked clock face centred at [height], or removes it when [atlas] is null. */
    fun setClock(
        atlas: PaperAtlas?,
        id: String,
        height: Float,
    ) {
        clockTexture?.release()
        clockTexture = atlas?.upload()
        clock = atlas?.get(id)
        clockHeight = height
    }

    /** Sends up one firework that bursts at the given point of the screen, both in 0..1 from the lower left. */
    fun launch(
        x: Float,
        y: Float,
    ) = fireworks.launch(x, y.coerceIn(0.45f, 0.93f))

    /** Arranges what is normally left to chance, for a still picture. */
    fun pose() = fireworks.pose()

    fun draw(frame: SceneFrame) {
        val scene = scene ?: return
        val palette = palette ?: return
        val air = frame.air
        advance(frame)
        isLively = false
        isSwift = false
        val recolored = table.update(palette, air)
        scene.performer?.shown = false
        collectActors(scene, frame)

        drawSky(scene, frame)
        GLES20.glEnable(GLES20.GL_BLEND)
        drawWonders(scene, frame)
        requireNotNull(atlasTexture).bind(0)
        if (air.night > 0.15f && air.clouds < 0.95f) drawStars(scene, air.night * (1f - 0.8f * air.clouds))
        if (display > 0f) drawFireworks(scene, frame)
        drawPaper(scene, frame, recolored)
        val performer = scene.performer
        if (performer?.shown == true) {
            enableAttributes(FilmReel.ATTRIBUTES)
            reel?.draw(performer.drawing, width, height, performer.scale, air.night)
        }
        drawFall(scene, frame, front = true)
        if (air.fireflies > 0.01f) drawFireflies(scene, air.fireflies)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    /** Lays a picture over everything, for a soft change from it to the scene. */
    fun cover(
        still: StillPass,
        opacity: Float,
        brightness: Float,
    ) {
        GLES20.glEnable(GLES20.GL_BLEND)
        enableAttributes(1)
        still.draw(opacity, brightness)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    fun release() {
        paper.program.release()
        sky.program.release()
        fall.program.release()
        stars.program.release()
        surface.program.release()
        sparks.release()
        rainbow?.release()
        aurora?.release()
        fireflies?.program?.release()
        atlasTexture?.release()
        clockTexture?.release()
        grain.release()
        reel?.release()
        reel = null
        scene = null
    }

    private fun advance(frame: SceneFrame) {
        val wind = frame.air.wind
        windPhase = wrap(windPhase + frame.dt * (0.9f + wind * 2.2f), TAU)
        swellPhase = wrap(swellPhase + frame.dt * (0.7f + wind * 0.9f), TAU)
        rainTime = wrap(rainTime + frame.dt * 1.7f, Particles.TIME_WRAP)
        slowTime = wrap(slowTime + frame.dt * (0.11f + wind * 0.06f), Particles.TIME_WRAP)
        twinkle = wrap(twinkle + frame.dt * 0.9f, TAU)
        curtains = wrap(curtains + frame.dt * 0.13f, TAU)
        cloudDrift += frame.dt * (0.5 + wind)
    }

    /** First pass: every actor of every layer goes into one buffer, uploaded once. */
    private fun collectActors(
        scene: PaperScene,
        frame: SceneFrame,
    ) {
        val quads = actorQuads
        quads.clear()
        drawOrbs(scene, frame, quads)
        actorRanges[0] = quads.quads
        val context = actorFrame?.takeIf { it.air === frame.air } ?: ActorFrame(frame.air).also { actorFrame = it }
        val moved = if (lastCamera.isNaN()) 0f else (frame.camera - lastCamera).toFloat()
        lastCamera = frame.camera
        context.dt = frame.dt
        context.viewWidth = aspect
        for (i in scene.layers.indices) {
            val layer = scene.layers[i]
            val spec = layer.spec
            val offset = frame.camera * spec.depth - cloudDrift * spec.wind
            layerOffsets[i] = (offset - floor(offset / spec.period) * spec.period).toFloat()
            context.layerOffset = layerOffsets[i]
            context.layerShift = moved * spec.depth
            context.layerPeriod = spec.period
            context.layerHaze = spec.haze
            for (actor in layer.actors) actor.draw(quads, context)
            actorRanges[i + 1] = quads.quads
        }
        scene.festoon?.draw(quads, aspect, windPhase, frame.air.night, frame.unfold)
        festoonEnd = quads.quads
        streamed.uploadStream(quads.sizeInBytes, quads.toNative())
    }

    private fun drawOrbs(
        scene: PaperScene,
        frame: SceneFrame,
        quads: QuadBuffer,
    ) {
        val air = frame.air
        finish.haze = 0f
        finish.shadow = 0.8f
        drawMeteor(scene, frame, quads)
        val sun = orbVisibility(air.sunHeight)
        if (sun > 0f) {
            // A closed sky leaves only a pale disc.
            finish.opacity = sun * (1f - air.ceiling)
            val scale = 1f + 0.12f * air.glow
            place.place(orbX(air.sunTravel), sunY(air.sunHeight), scale)
            scene.sunHalo.draw(quads, place, finish, pose)
            place.place(orbX(air.sunTravel), sunY(air.sunHeight), scale)
            scene.sun.draw(quads, place, finish, pose)
            drawRays(scene, air, sun, quads)
        }
        if (air.flash > 0.22f) {
            finish.opacity = clamp01(air.flash * 1.3f)
            place.place(aspect * air.strikeX, 0.93f, 1f, flip = air.strikeX > 0.5f)
            scene.bolt.draw(quads, place, finish, pose)
        }
        val moon = smoothstep(0.35f, 0.8f, air.night)
        if (moon > 0f) {
            finish.opacity = moon * (1f - 0.95f * air.ceiling)
            place.place(aspect * MOON_X, moonY(air.night), 1f)
            scene.moon.draw(quads, place, finish, pose)
        }
        if (air.ceiling > 0.02f) drawCeiling(scene, air, quads)
    }

    private fun drawMeteor(
        scene: PaperScene,
        frame: SceneFrame,
        quads: QuadBuffer,
    ) {
        val air = frame.air
        if (!shootingStars || air.night < 0.8f || air.clouds > 0.7f || air.ceiling > 0.1f) return
        meteors.advance(frame.tick, aspect)
        isSwift = meteors.falling
        if (!isSwift) return
        finish.opacity = meteors.brightness
        // A sunbeam, squeezed to a hair and pointing back along the flight.
        place.place(meteors.x * aspect, meteors.y, 1f, angle = meteors.heading + TAU / 2f)
        place.stretch(0.05f + 0.19f * meteors.tail, 0.026f)
        scene.sunRay.draw(quads, place, finish, pose, Ink.MOON, Ink.MOON)
        // The same again, shorter, for the glowing head.
        place.stretch(0.4f, 1.3f)
        scene.sunRay.draw(quads, place, finish, pose, Ink.MOON, Ink.MOON)
    }

    private fun drawFireworks(
        scene: PaperScene,
        frame: SceneFrame,
    ) {
        val strength = smoothstep(0.55f, 0.9f, frame.air.night) * (1f - 0.85f * frame.air.ceiling)
        if (strength <= 0f) return
        fireworks.intensity = display
        fireworks.advance(frame.tick)
        isLively = fireworks.burning
        if (!isLively) return
        particles.bind()
        indices.bind()
        enableAttributes(2)
        sparks.begin(scene.atlas[SystemArt.GLINT], aspect)
        for (shell in fireworks.shells) if (shell.burning) sparks.draw(shell, strength)
    }

    /** Two banks of low cloud that close the sky. They drift at different speeds. */
    private fun drawCeiling(
        scene: PaperScene,
        air: Atmosphere,
        quads: QuadBuffer,
    ) {
        finish.opacity = air.ceiling
        for (bank in 1 downTo 0) {
            val drift = cloudDrift * CEILING_SPEED * (1.0 + 0.6 * (1 - bank)) + bank * 0.37
            var x = -(drift - floor(drift / CEILING_PERIOD) * CEILING_PERIOD).toFloat()
            while (x < aspect + CEILING_PERIOD / 2f) {
                place.place(x, CEILING_HEIGHT - bank * 0.045f, 1f, flip = bank == 1)
                scene.ceiling.draw(quads, place, finish, pose)
                x += CEILING_PERIOD
            }
        }
    }

    /** Beams that fan out below the sun and breathe slowly. Only a clear sky shows them. */
    private fun drawRays(
        scene: PaperScene,
        air: Atmosphere,
        sun: Float,
        quads: QuadBuffer,
    ) {
        val strength = air.sunshine * sun
        if (strength < 0.05f) return
        for (i in 0 until RAYS) {
            val sway = 0.05f * sin(twinkle + i * 2.1f)
            finish.opacity = strength * (0.17f + 0.08f * sin(twinkle * (1 + i % 2) + i * 1.7f))
            place.place(orbX(air.sunTravel), sunY(air.sunHeight), 1f, angle = -RAY_FIRST - i * RAY_STEP + sway)
            scene.sunRay.draw(quads, place, finish, pose)
        }
    }

    private fun drawSky(
        scene: PaperScene,
        frame: SceneFrame,
    ) {
        val air = frame.air
        // While layers are still rising there is sky where they will be.
        val floor = if (frame.unfold < 1f) 0f else scene.skyFloor
        val night = smoothstep(0.4f, 0.7f, air.night)
        val orbX = lerp(orbX(air.sunTravel), aspect * MOON_X, night)
        val orbY = lerp(sunY(air.sunHeight), moonY(air.night), night)
        val rings = lerp(0.40f, 0.30f, air.night) * (1f - air.ceiling) + 0.22f * air.glow * (1f - air.ceiling)
        sky.program.use()
        grain.bind(1)
        GLES20.glUniform2f(sky.aspect, aspect, floor)
        GLES20.glUniform3fv(sky.top, 1, table.skyTop, 0)
        GLES20.glUniform3fv(sky.middle, 1, table.skyMiddle, 0)
        GLES20.glUniform3fv(sky.low, 1, table.skyLow, 0)
        GLES20.glUniform3fv(sky.halo, 1, table.halo, 0)
        // The last component is one and a half pixels, in units of ring width.
        GLES20.glUniform4f(sky.orb, orbX, orbY, clamp01(rings), 1.5f / height / 0.115f)
        GLES20.glUniform2f(sky.grainStyle, height / PaperGrain.texelsFor(scene.atlas.density), frame.grain * 0.22f)
        skyQuad.bind()
        enableAttributes(1)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    private fun drawWonders(
        scene: PaperScene,
        frame: SceneFrame,
    ) {
        val air = frame.air
        // While layers are still rising there is sky where they will be.
        val floor = if (frame.unfold < 1f) 0f else scene.skyFloor
        if (air.rainbow > 0.01f) {
            val pass = rainbow ?: WonderPass(WonderPass.RAINBOW).also { rainbow = it }
            // Opposite the sun, with its foot behind the hills.
            pass.draw(aspect, floor, aspect * (1f - 0.62f * air.sunTravel), 0.43f, air.rainbow * (1f - air.ceiling))
        }
        if (air.aurora > 0.01f) {
            val pass = aurora ?: WonderPass(WonderPass.AURORA).also { aurora = it }
            pass.draw(aspect, floor, curtains, 0f, air.aurora * air.night * (1f - air.ceiling))
        }
    }

    /** Low over the grass, each one lighting up in its own rhythm. */
    private fun drawFireflies(
        scene: PaperScene,
        strength: Float,
    ) {
        begin(fireflies ?: ParticleProgram(Shaders.FIREFLY_VERTEX).also { fireflies = it })
        val program = requireNotNull(fireflies)
        GLES20.glUniform4f(program.fall, twinkle, aspect, 0f, 0f)
        setRegion(program, scene.atlas[SystemArt.GLINT])
        val count = (38 * (aspect / 0.45f).coerceIn(1f, 2.4f)).toInt()
        // A small bright body in a wide, faint glow.
        GLES20.glUniform4f(program.shape, 0.0150f, 0.0150f, 0f, 0f)
        GLES20.glUniform4f(program.color, 0.72f, 0.78f, 0.34f, 0.42f * strength)
        drawQuads(0, count)
        GLES20.glUniform4f(program.shape, 0.0036f, 0.0036f, 0f, 0f)
        GLES20.glUniform4f(program.color, 1f, 0.97f, 0.68f, strength)
        drawQuads(0, count)
    }

    private fun drawPaper(
        scene: PaperScene,
        frame: SceneFrame,
        recolored: Boolean,
    ) {
        paper.program.use()
        grain.bind(1)
        if (recolored) GLES20.glUniform4fv(paper.inks, Ink.COUNT, table.inks, 0)
        GLES20.glUniform1f(paper.grainStrength, frame.grain * 0.34f)
        indices.bind()
        enableAttributes(5)
        resetLayerUniforms(frame)

        if (actorRanges[0] > 0) {
            bindVertices(streamed)
            drawQuads(0, actorRanges[0])
        }
        val middle = scene.layers.size / 2
        for (i in scene.layers.indices) {
            val layer = scene.layers[i]
            if (layer.spec.clockBehind && clock != null && frame.clock > 0.004f) drawClock(frame)
            drawLayer(scene, layer, i, frame)
            // Part of the weather falls behind the nearer hills, which gives it depth.
            if (i == middle && drawFall(scene, frame, front = false)) {
                paper.program.use()
                enableAttributes(5)
            }
        }
        val hanging = actorRanges[scene.layers.size]
        if (scene.festoon != null) {
            resetLayerUniforms(frame)
            bindVertices(streamed)
            drawQuads(hanging, festoonEnd - hanging)
        }
    }

    private fun drawLayer(
        scene: PaperScene,
        layer: PaperLayer,
        index: Int,
        frame: SceneFrame,
    ) {
        val spec = layer.spec
        val rise = riseOf(index, scene.layers.size, frame.unfold)
        val opacity = if (spec.clouds) smoothstep(0.02f, 0.16f, frame.air.clouds) else 1f
        if (opacity <= 0f) return
        // Fog swallows the distance first.
        val fog = frame.air.veil * (0.78f - 0.55f * spec.depth).coerceAtLeast(0.06f)
        GLES20.glUniform4f(paper.haze, table.haze[0], table.haze[1], table.haze[2], fog)
        GLES20.glUniform2f(paper.style, frame.shadow, opacity)
        val swellK = TAU / spec.period * SWELL_WAVES
        val direction = if (index % 2 == 0) 1f else -1f
        val gust = (0.35f + frame.air.wind) * WIND_REACH
        GLES20.glUniform4f(paper.wind, windPhase, gust, swellPhase * direction, swellK)

        if (layer.quadCount > 0) {
            bindVertices(staticMesh)
            var x = -layerOffsets[index] - spec.period
            if (spec.centered) x += wrap(aspect / 2f, spec.period)
            while (x + layer.minX < aspect) {
                if (x + layer.maxX > 0f) {
                    setView(x, rise)
                    drawQuads(layer.firstQuad, layer.quadCount)
                }
                x += spec.period
            }
        }
        // Between the water and whatever floats on it.
        if (layer.wet != null && drawSurface(scene, layer.wet, frame.air, rise)) {
            paper.program.use()
            enableAttributes(5)
        }
        val first = actorRanges[index]
        val count = actorRanges[index + 1] - first
        if (count > 0) {
            bindVertices(streamed)
            setView(0f, rise)
            drawQuads(first, count)
        }
    }

    private fun drawClock(frame: SceneFrame) {
        val sprite = clock ?: return
        requireNotNull(clockTexture).bind(0)
        resetLayerUniforms(frame)
        finish.haze = 0f
        finish.shadow = 0.9f
        finish.opacity = clamp01(frame.unfold * 1.4f - 0.4f) * frame.clock
        val start = actorQuads.quads
        place.place(aspect / 2f, clockHeight, 1f)
        finish.ink = if (darkClock) Ink.DARK else sprite.cutout.ink
        finish.detail = if (darkClock) Ink.DARK else sprite.cutout.detail
        actorQuads.sprite(sprite, place, finish)
        streamed.uploadStream(actorQuads.sizeInBytes, actorQuads.toNative())
        bindVertices(streamed)
        drawQuads(start, 1)
        requireNotNull(atlasTexture).bind(0)
    }

    private fun drawStars(
        scene: PaperScene,
        strength: Float,
    ) {
        val star = scene.atlas[SystemArt.STAR]
        begin(stars)
        GLES20.glUniform4f(stars.fall, twinkle, aspect, 0f, 0f)
        setRegion(stars, star)
        GLES20.glUniform4f(stars.color, 1f, 0.97f, 0.88f, strength)
        drawQuads(0, (110 + 90 * aspect).toInt().coerceAtMost(Particles.CAPACITY))
    }

    /** @return true when anything was drawn, in which case GL state has to be restored. */
    private fun drawFall(
        scene: PaperScene,
        frame: SceneFrame,
        front: Boolean,
    ): Boolean {
        val air = frame.air
        val leaves = if (litter == Litter.NONE || air.rain > 0.2f || air.snow > 0.2f) 0f else 0.10f + air.wind * 0.12f
        if (air.rain < 0.02f && air.snow < 0.02f && leaves == 0f) return false
        begin(fall)
        // Tablets are wider and need more pieces for the same density.
        val spread = (aspect / 0.45f).coerceIn(1f, 1.9f)
        if (air.rain >= 0.02f) {
            if (front) {
                rain(scene, air, count = 0.75f * spread, length = 0.030f, width = 0.0012f, alpha = 0.62f)
                rain(scene, air, count = 0.24f * spread, length = 0.066f, width = 0.0023f, alpha = 0.42f)
            } else {
                rain(scene, air, count = 1f * spread, length = 0.019f, width = 0.0009f, alpha = 0.55f)
            }
        }
        if (air.snow >= 0.02f) {
            if (front) {
                snow(scene, air, SystemArt.FLAKE, count = 1.3f * spread, size = 0.0026f, alpha = 0.94f)
                // Flakes close to the eye are large, soft and few.
                snow(scene, air, SystemArt.FLAKE_NEAR, count = 0.32f * spread, size = 0.0092f, alpha = 0.80f)
            } else {
                snow(scene, air, SystemArt.FLAKE, count = 1.8f * spread, size = 0.0016f, alpha = 0.85f)
            }
        }
        if (leaves > 0f) {
            val near = if (front) 1f else 0.62f
            setRegion(fall, scene.atlas[SystemArt.LEAF])
            val petals = litter == Litter.PETALS
            val size = (if (petals) 0.0040f else 0.0055f) * near
            GLES20.glUniform4f(fall.fall, slowTime, aspect, 0.16f + air.wind * 0.3f, 0f)
            GLES20.glUniform4f(fall.shape, size, size, 0f, 0f)
            GLES20.glUniform4f(fall.motion, 0.035f, 7f, 0.8f, 1f)
            val ink = (if (petals) Ink.LEAF_3 else Ink.LEAF_2).ordinal * 4
            GLES20.glUniform4f(fall.color, table.inks[ink], table.inks[ink + 1], table.inks[ink + 2], 1f)
            drawQuads(0, particleCount(leaves * spread * 0.32f))
        }
        return true
    }

    /** One curtain of rain. Several at different distances give a downpour its depth. */
    private fun rain(
        scene: PaperScene,
        air: Atmosphere,
        count: Float,
        length: Float,
        width: Float,
        alpha: Float,
    ) {
        val slant = 0.06f + air.wind * 0.26f
        val lit = 1f - air.night * 0.45f
        setRegion(fall, scene.atlas[SystemArt.DROP])
        GLES20.glUniform4f(fall.fall, rainTime, aspect, slant, 0f)
        // On small pictures a drop is still at least about a pixel wide.
        GLES20.glUniform4f(fall.shape, maxOf(width, 1.6f / height), length * (0.6f + 0.4f * air.rain), -slant * 0.8f, 0f)
        GLES20.glUniform4f(fall.motion, 0f, 0f, 0f, 0f)
        GLES20.glUniform4f(fall.color, 0.84f * lit, 0.91f * lit, 0.97f * lit, alpha)
        drawQuads(0, particleCount(count * air.rain))
    }

    private fun snow(
        scene: PaperScene,
        air: Atmosphere,
        art: String,
        count: Float,
        size: Float,
        alpha: Float,
    ) {
        val lit = 1f - air.night * 0.28f
        setRegion(fall, scene.atlas[art])
        GLES20.glUniform4f(fall.fall, slowTime, aspect, 0.03f + air.wind * 0.3f + 0.25f * air.snow * air.snow, 0f)
        GLES20.glUniform4f(fall.shape, size, size, 0f, 0f)
        GLES20.glUniform4f(fall.motion, 0.018f, 3f, 0f, 1f)
        GLES20.glUniform4f(fall.color, lit, lit, lit, alpha)
        drawQuads(0, particleCount(count * air.snow))
    }

    /**
     * What the weather does to open water and wet roads: rings under rain, glitter under the sun.
     *
     * @return true when anything was drawn, in which case GL state has to be restored.
     */
    private fun drawSurface(
        scene: PaperScene,
        band: WetBand,
        air: Atmosphere,
        rise: Float,
    ): Boolean {
        val raining = air.rain > 0.04f
        val glitter = if (band.water) air.sunshine else 0f
        if (rise != 0f || (!raining && glitter < 0.08f)) return false
        begin(surface)
        // More water, more pieces. Tall bands and wide screens both count.
        val area = ((band.top - band.bottom) / 0.05f).coerceIn(0.3f, 2f) * (aspect / 0.45f).coerceIn(1f, 2f)
        if (raining) {
            setRegion(surface, scene.atlas[SystemArt.RIPPLE])
            GLES20.glUniform4f(surface.fall, rainTime, aspect, 0f, 0f)
            GLES20.glUniform4f(surface.shape, 0.0088f, 0.0025f, 0f, 0f)
            GLES20.glUniform4f(surface.motion, band.bottom, band.top, 0f, 0f)
            val lit = 1f - air.night * 0.5f
            GLES20.glUniform4f(surface.color, 0.88f * lit, 0.94f * lit, lit, if (band.water) 0.62f else 0.42f)
            drawQuads(0, particleCount(0.15f * area * air.rain))
        } else {
            setRegion(surface, scene.atlas[SystemArt.GLINT])
            GLES20.glUniform4f(surface.fall, slowTime * 4f, aspect, 0f, 0f)
            GLES20.glUniform4f(surface.shape, 0.0062f, 0.0013f, 0f, 0f)
            GLES20.glUniform4f(surface.motion, band.bottom, band.top, 1f, 0f)
            GLES20.glUniform4f(surface.color, 1f, 0.98f - 0.12f * air.glow, 0.92f - 0.3f * air.glow, 0.85f * glitter)
            drawQuads(0, particleCount(0.12f * area))
        }
        return true
    }

    private fun begin(program: ParticleProgram) {
        program.program.use()
        particles.bind()
        indices.bind()
        enableAttributes(2)
        GLES20.glUniform1f(program.grainStrength, 0f)
    }

    private fun particleCount(density: Float) = (density * Particles.CAPACITY).toInt().coerceIn(0, Particles.CAPACITY)

    private fun setRegion(
        program: ParticleProgram,
        sprite: Sprite,
    ) = GLES20.glUniform4f(program.region, sprite.u0, sprite.v0, sprite.u1, sprite.v1)

    private fun resetLayerUniforms(frame: SceneFrame) {
        GLES20.glUniform4f(paper.haze, 0f, 0f, 0f, 0f)
        GLES20.glUniform2f(paper.style, frame.shadow, 1f)
        GLES20.glUniform4f(paper.wind, 0f, 0f, 0f, 0f)
        setView(0f, 0f)
    }

    private fun setView(
        x: Float,
        y: Float,
    ) = GLES20.glUniform4f(paper.view, x, y, 2f / aspect, 2f)

    /**
     * Vertical offset of a layer while the scene unfolds.
     *
     * The nearest sheet rises first and the others follow from behind it, so no gap ever opens.
     */
    private fun riseOf(
        index: Int,
        count: Int,
        unfold: Float,
    ): Float {
        if (unfold >= 1f) return 0f
        val delay = (count - 1 - index) / count.toFloat() * 0.5f
        val t = clamp01((unfold - delay) / 0.5f)
        return (easeOutBack(t) - 1f) * 0.42f
    }

    private fun orbX(travel: Float) = aspect * lerp(0.14f, 0.86f, travel)

    private fun sunY(height: Float) = lerp(0.52f, 0.86f, sin(clamp01(height) * 1.5708f)) + minOf(0f, height) * 0.9f

    private fun moonY(night: Float) = lerp(0.70f, 0.845f, smoothstep(0.35f, 1f, night))

    private fun orbVisibility(height: Float) = smoothstep(-0.22f, -0.08f, height)

    private fun bindVertices(buffer: GlBuffer) {
        buffer.bind()
        val stride = QuadBuffer.BYTES_PER_VERTEX
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, stride, 0)
        GLES20.glVertexAttribPointer(1, 2, GLES20.GL_FLOAT, false, stride, 8)
        GLES20.glVertexAttribPointer(2, 2, GLES20.GL_FLOAT, false, stride, 16)
        GLES20.glVertexAttribPointer(3, 4, GLES20.GL_UNSIGNED_BYTE, false, stride, 24)
        GLES20.glVertexAttribPointer(4, 4, GLES20.GL_UNSIGNED_BYTE, true, stride, 28)
    }

    private fun enableAttributes(count: Int) {
        for (i in attributes until count) GLES20.glEnableVertexAttribArray(i)
        for (i in count until attributes) GLES20.glDisableVertexAttribArray(i)
        attributes = count
    }

    private fun uploadIndices() {
        val data = ByteBuffer.allocateDirect(MAX_QUADS * 12).order(ByteOrder.nativeOrder()).asShortBuffer()
        for (quad in 0 until MAX_QUADS) {
            val v = quad * 4
            for (corner in QUAD_CORNERS) data.put((v + corner).toShort())
        }
        data.flip()
        indices.uploadStatic(MAX_QUADS * 12, data)
    }

    private class PaperProgram {
        val program = GlProgram(Shaders.PAPER_VERTEX, Shaders.PAPER_FRAGMENT, Shaders.PAPER_ATTRIBUTES)
        val view = program.uniform("uView")
        val wind = program.uniform("uWind")
        val inks = program.uniform("uInk")
        val haze = program.uniform("uHaze")
        val style = program.uniform("uStyle")
        val grainStrength = program.uniform("uGrainStrength")

        init {
            program.use()
            GLES20.glUniform1i(program.uniform("uAtlas"), 0)
            GLES20.glUniform1i(program.uniform("uGrain"), 1)
        }
    }

    private class SkyProgram {
        val program = GlProgram(Shaders.SKY_VERTEX, Shaders.SKY_FRAGMENT, Shaders.SKY_ATTRIBUTES)
        val aspect = program.uniform("uAspect")
        val top = program.uniform("uTop")
        val middle = program.uniform("uMiddle")
        val low = program.uniform("uLow")
        val halo = program.uniform("uHalo")
        val orb = program.uniform("uOrb")
        val grainStyle = program.uniform("uGrainStyle")

        init {
            program.use()
            GLES20.glUniform1i(program.uniform("uGrain"), 1)
        }
    }

    private class ParticleProgram(
        vertexSource: String,
    ) {
        val program = GlProgram(vertexSource, Shaders.PAPER_FRAGMENT, Shaders.PARTICLE_ATTRIBUTES)
        val fall = program.uniform("uFall")
        val shape = program.uniform("uShape")
        val motion = program.uniform("uMotion")
        val region = program.uniform("uRegion")
        val color = program.uniform("uColor")
        val grainStrength = program.uniform("uGrainStrength")

        init {
            program.use()
            GLES20.glUniform1i(program.uniform("uAtlas"), 0)
            GLES20.glUniform1i(program.uniform("uGrain"), 1)
        }
    }

    private companion object {
        /** The most a 16-bit index can address. */
        const val MAX_QUADS = 16_384
        const val SWELL_WAVES = 3f
        const val WIND_REACH = 0.011f
        const val MOON_X = 0.70f
        const val RAYS = 6
        const val CEILING_PERIOD = 0.46f
        const val CEILING_HEIGHT = 1.0f
        const val CEILING_SPEED = 0.006
        const val RAY_FIRST = 0.35f
        const val RAY_STEP = 0.49f
        val QUAD_CORNERS = intArrayOf(0, 1, 2, 0, 2, 3)
    }
}
