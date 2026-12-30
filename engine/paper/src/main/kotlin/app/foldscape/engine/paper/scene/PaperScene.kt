package app.foldscape.engine.paper.scene

import app.foldscape.engine.paper.actor.Actor
import app.foldscape.engine.paper.actor.Performer
import app.foldscape.engine.paper.art.PaperAtlas
import app.foldscape.engine.paper.render.Festoon
import app.foldscape.engine.paper.render.QuadBuffer
import app.foldscape.engine.theme.ControlTable
import app.foldscape.engine.theme.LayerSpec

/** One layer, ready to draw. */
class PaperLayer internal constructor(
    val spec: LayerSpec,
    val firstQuad: Int,
    val quadCount: Int,
    /** Horizontal extent of the static geometry, which may overhang the period. */
    val minX: Float,
    val maxX: Float,
    val actors: Array<Actor>,
    /** Where rain makes rings and the sun glitters, if anywhere. */
    val wet: WetBand?,
)

/** A strip of open water or road between two heights. */
class WetBand(
    val bottom: Float,
    val top: Float,
    val water: Boolean,
)

/** A compiled theme: everything the renderer needs, with no strings left in it. */
class PaperScene internal constructor(
    val atlas: PaperAtlas,
    /** All scenery that never changes shape. Empty once the renderer has uploaded it. */
    val mesh: QuadBuffer,
    val layers: Array<PaperLayer>,
    val controls: ControlTable,
    /** Below this height the sky is always hidden, so it is not painted. */
    val skyFloor: Float,
    val sun: Rig,
    val sunHalo: Rig,
    val moon: Rig,
    val sunRay: Rig,
    val bolt: Rig,
    val ceiling: Rig,
    /** What hangs from the upper edge on feast days, if anything. */
    val festoon: Festoon?,
    /** The film this scene plays, if it has one. */
    val performer: Performer?,
    /** See [app.foldscape.engine.theme.ThemeManifest.studio]. */
    val studio: Boolean,
)
