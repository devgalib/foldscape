package app.foldscape.engine.paper.scene

import app.foldscape.engine.core.SeededRandom
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.actor.Actor
import app.foldscape.engine.paper.actor.ActorFactory
import app.foldscape.engine.paper.actor.Performer
import app.foldscape.engine.paper.art.ArtLibrary
import app.foldscape.engine.paper.art.PaperAtlas
import app.foldscape.engine.paper.film.Film
import app.foldscape.engine.paper.render.Affine
import app.foldscape.engine.paper.render.Festoon
import app.foldscape.engine.paper.render.Finish
import app.foldscape.engine.paper.render.PaperGrain
import app.foldscape.engine.paper.render.QuadBuffer
import app.foldscape.engine.theme.ControlTable
import app.foldscape.engine.theme.LayerSpec
import app.foldscape.engine.theme.PropSpec
import app.foldscape.engine.theme.RidgeProfile
import app.foldscape.engine.theme.RidgeShape
import app.foldscape.engine.theme.RidgeSpec
import app.foldscape.engine.theme.ScatterSpec
import app.foldscape.engine.theme.ThemeManifest
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Ids that every art library must provide, because the sky uses them in all themes. */
object SystemArt {
    const val SUN = "sun"
    const val SUN_HALO = "sun_halo"
    const val MOON = "moon"
    const val STAR = "star"
    const val DROP = "drop"
    const val FLAKE = "flake"
    const val FLAKE_NEAR = "flake_near"
    const val LEAF = "leaf"
    const val SUN_RAY = "sun_ray"
    const val BOLT = "bolt"
    const val CEILING = "ceiling"
    const val RIPPLE = "ripple"
    const val GLINT = "glint"

    /** One straight piece of cord, stretched to whatever length hangs from the screen. */
    const val CORD = "festoon_cord"
    const val CORD_LENGTH = 100f
    val ORNAMENTS = listOf("festoon_fanous", "festoon_globe", "festoon_crescent", "festoon_star")

    /** Only baked while the lanterns hang. */
    val FESTOON = ORNAMENTS + CORD
    val ALL = listOf(SUN, SUN_HALO, MOON, STAR, DROP, FLAKE, FLAKE_NEAR, LEAF, SUN_RAY, BOLT, CEILING, RIPPLE, GLINT)
}

/**
 * Compiles a [ThemeManifest] into a [PaperScene].
 *
 * This is where authoring convenience is traded for speed: names become indices, scatters become
 * vertices, and hidden paper is trimmed away. It runs once per theme and screen size.
 */
class SceneCompiler(
    private val theme: ThemeManifest,
    private val art: ArtLibrary,
    private val atlas: PaperAtlas,
    private val films: (String) -> Film,
) {
    private val mesh =
        QuadBuffer(
            2048,
            atlas.width / PaperGrain.texelsFor(atlas.density),
            atlas.height / PaperGrain.texelsFor(atlas.density),
        )
    private val rigs = HashMap<String, Rig>()
    private val controls = ControlTable(theme)
    private val finish = Finish()
    private val place = Affine()
    private val pose = Pose()
    private val floors = trim()
    private var performer: Performer? = null

    fun compile(): PaperScene =
        PaperScene(
            atlas = atlas,
            mesh = mesh,
            layers = theme.layers.map(::compileLayer).toTypedArray(),
            controls = controls,
            skyFloor = floors.sky,
            sun = rig(SystemArt.SUN),
            sunHalo = rig(SystemArt.SUN_HALO),
            moon = rig(SystemArt.MOON),
            sunRay = rig(SystemArt.SUN_RAY),
            bolt = rig(SystemArt.BOLT),
            ceiling = rig(SystemArt.CEILING),
            festoon = if (SystemArt.CORD in atlas) Festoon(::rig) else null,
            performer = performer,
            studio = theme.studio,
        )

    private fun compileLayer(layer: LayerSpec): PaperLayer {
        val first = mesh.quads
        mesh.resetExtent()
        val ridges = layer.items.map { (it as? RidgeSpec)?.let { ridge -> RidgeProfile(ridge, layer.period) } }
        var ground: RidgeProfile? = null
        layer.items.forEachIndexed { index, item ->
            val next = ridges.drop(index + 1).firstNotNullOfOrNull { it }
            when (item) {
                is RidgeSpec -> ground = ridges[index]?.also { addRidge(layer, item, it) }
                is PropSpec -> addProp(layer, item, if (item.behind) next else ground)
                is ScatterSpec -> addScatter(layer, item, if (item.behind) next else ground)
            }
        }
        val actors: List<Actor> =
            theme.actors.filter { it.layer == layer.id }.map { ActorFactory.create(it, controls, ::rig, films) }
        actors.firstNotNullOfOrNull { it as? Performer }?.let { performer = it }
        val quads = mesh.quads - first
        return PaperLayer(
            spec = layer,
            firstQuad = first,
            quadCount = quads,
            minX = if (quads == 0) 0f else mesh.minX,
            maxX = if (quads == 0) 0f else mesh.maxX,
            actors = actors.toTypedArray(),
            wet = floors.wet[layer],
        )
    }

    private fun addRidge(
        layer: LayerSpec,
        spec: RidgeSpec,
        profile: RidgeProfile,
    ) {
        val segments = segmentsFor(spec)
        val step = layer.period / segments
        val strips = atlas.ridge
        val heights = FloatArray(segments + 1) { profile.heightAt((it % segments) * step) }
        // Bands are measured at right angles to the crest, so steep slopes stretch them vertically.
        val stretch =
            FloatArray(segments + 1) {
                val before = heights[if (it == 0) segments - 1 else it - 1]
                val after = heights[if (it == segments) 1 else it + 1]
                val slope = (after - before) / (2 * step)
                min(2.4f, sqrt(1f + slope * slope))
            }
        finish.ink = Ink.named(spec.ink)
        finish.detail = Ink.named(spec.fill)
        finish.haze = layer.haze
        finish.sway = 0f
        finish.shadow = 1f
        finish.opacity = 1f
        finish.swell = spec.swell / MAX_SWELL
        val grain = PaperAtlas.UNITS * atlas.density / PaperGrain.texelsFor(atlas.density)
        val floor = floors.byRidge.getValue(spec)
        for (i in 0 until segments) {
            val x0 = i * step
            val x1 = (i + 1) * step
            val lit0 = heights[i] - strips.bandDepth * stretch[i]
            val lit1 = heights[i + 1] - strips.bandDepth * stretch[i + 1]
            mesh.slice(
                x0,
                x1,
                heights[i] + strips.shadowReach * stretch[i],
                heights[i + 1] + strips.shadowReach * stretch[i + 1],
                lit0,
                lit1,
                strips.edgeU,
                strips.shadowTop,
                strips.edgeBottom,
                grain,
                finish,
            )
            mesh.slice(x0, x1, lit0, lit1, floor, floor, strips.fadeU, strips.fadeTop, strips.fadeBottom, grain, finish)
        }
        finish.swell = 0f
    }

    private fun addProp(
        layer: LayerSpec,
        spec: PropSpec,
        ground: RidgeProfile?,
    ) {
        val y = spec.y ?: standing(layer, ground, spec.x)
        stand(layer, spec.art, spec.x, y - spec.sink, spec.scale, spec.flip, spec.sway, spec.ink, spec.detail)
    }

    private fun addScatter(
        layer: LayerSpec,
        spec: ScatterSpec,
        ground: RidgeProfile?,
    ) {
        val random = SeededRandom(spec.seed)
        val pitch = (spec.to - spec.from) / spec.count

        class Item(
            val art: String,
            val x: Float,
            val y: Float,
            val scale: Float,
            val flip: Boolean,
            val ink: String?,
        )
        val items =
            List(spec.count) { i ->
                val x = spec.from + (i + 0.5f + random.range(-spec.jitter, spec.jitter)) * pitch
                val depth = spec.sink + spec.spread * random.nextFloat()
                Item(
                    art = spec.art[random.index(spec.art.size)],
                    x = x,
                    y = (spec.y ?: standing(layer, ground, x)) - depth,
                    scale = random.range(spec.minScale, spec.maxScale),
                    flip = random.nextFloat() < 0.5f,
                    ink = if (spec.inks.isEmpty()) null else spec.inks[random.index(spec.inks.size)],
                )
            }
        // Lower on the slope means nearer to the viewer.
        for (item in items.sortedByDescending { it.y }) {
            stand(layer, item.art, item.x, item.y, item.scale, item.flip, spec.sway, item.ink, null)
        }
    }

    private fun stand(
        layer: LayerSpec,
        art: String,
        x: Float,
        y: Float,
        scale: Float,
        flip: Boolean,
        sway: Float,
        ink: String?,
        detail: String?,
    ) {
        finish.haze = layer.haze
        finish.sway = sway
        finish.shadow = 1f
        finish.opacity = 1f
        place.place(x, y, scale, flip)
        rig(art).draw(mesh, place, finish, pose, ink?.let(Ink::named), detail?.let(Ink::named))
        finish.sway = 0f
    }

    private fun standing(
        layer: LayerSpec,
        ground: RidgeProfile?,
        x: Float,
    ): Float = requireNotNull(ground) { "layer ${layer.id}: a prop needs either y or a ridge" }.heightAt(x)

    private fun rig(id: String): Rig = rigs.getOrPut(id) { Rig.build(id, art, atlas) }

    /** Whole multiples of the ridge's own corners, so that sharp peaks land on a vertex. */
    private fun segmentsFor(spec: RidgeSpec): Int {
        val corners = max(2, spec.waves) * 2
        return when (spec.shape) {
            RidgeShape.FLAT -> if (spec.swell > 0f) 48 else 1
            RidgeShape.JAGGED -> corners * RidgeProfile.JAGGED_DETAIL
            RidgeShape.SCALLOP -> spec.waves * 12
            else -> corners * ceil(108f / corners).toInt()
        }
    }

    private class Floors(
        val byRidge: Map<RidgeSpec, Float>,
        val wet: Map<LayerSpec, WetBand>,
        val sky: Float,
    )

    /**
     * Finds how far down each ridge is visible.
     *
     * Walking from the front, everything below the lowest crest seen so far is covered. A ridge
     * behind it can stop there. On a phone this removes roughly half of all painted pixels.
     */
    private fun trim(): Floors {
        val result = java.util.IdentityHashMap<RidgeSpec, Float>()
        val wet = java.util.IdentityHashMap<LayerSpec, WetBand>()
        var covered = 0f
        for (layer in theme.layers.asReversed()) {
            wetBand(layer, covered)?.let { wet[layer] = it }
            for (item in layer.items.asReversed()) {
                if (item !is RidgeSpec) continue
                result[item] = if (covered == 0f) BELOW_SCREEN else covered - OVERLAP
                val profile = RidgeProfile(item, layer.period)
                val lowest = (0 until SAMPLES).minOf { profile.heightAt(layer.period * it / SAMPLES) }
                covered = max(covered, lowest - item.swell)
            }
        }
        return Floors(result, wet, max(0f, covered - OVERLAP))
    }

    /** The part of a water or road surface that nearer layers leave visible, where raindrops land. */
    private fun wetBand(
        layer: LayerSpec,
        covered: Float,
    ): WetBand? {
        val surfaces = layer.items.filterIsInstance<RidgeSpec>().filter { it.shape == RidgeShape.FLAT || it.swell > 0f }
        val top = surfaces.maxOfOrNull { it.base - it.height } ?: return null
        return if (top - covered < THINNEST_BAND) null else WetBand(covered, top, water = surfaces.any { it.ink.startsWith("WATER") })
    }

    companion object {
        /** Swell amplitude, in world units, that a full vertex byte stands for. */
        const val MAX_SWELL = 0.02f
        private const val BELOW_SCREEN = -0.14f
        private const val OVERLAP = 0.035f
        private const val THINNEST_BAND = 0.008f
        private const val SAMPLES = 256
    }
}
