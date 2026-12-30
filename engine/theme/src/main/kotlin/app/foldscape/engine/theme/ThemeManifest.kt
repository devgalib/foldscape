package app.foldscape.engine.theme

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A complete theme as authored in `theme.json`.
 *
 * The manifest is the single source of truth for both halves of the app: the engine compiles
 * it into geometry and actors, and the settings screen builds its controls from the same file.
 * Adding an actor with controls therefore needs no UI code.
 *
 * World space: y runs from 0 at the bottom of the screen to 1 at the top, and x uses the same
 * unit, so art keeps its proportions on every aspect ratio.
 */
@Serializable
data class ThemeManifest(
    val schema: Int,
    val id: String,
    val name: String,
    val tagline: String,
    /** Id of the base palette, resolved by the theme catalog. */
    val palette: String,
    /** The shelf this theme stands on in the settings screen. */
    val collection: ThemeCollection = ThemeCollection.LANDSCAPES,
    /** The real place a theme portrays, so that its own sun and weather can be shown. */
    val place: PlaceSpec? = null,
    /** Snowy country in which northern lights are believable. */
    val aurora: Boolean = false,
    /** Grass and warm evenings, with fireflies on some of them. */
    val fireflies: Boolean = false,
    /** Back to front. */
    val layers: List<LayerSpec>,
    val actors: List<ActorSpec> = emptyList(),
) {
    companion object {
        /** Bump when a change would make older parsers misread a file. */
        const val SCHEMA_VERSION = 1
    }
}

@Serializable
enum class ThemeCollection {
    /** Imaginary landscapes. */
    @SerialName("landscapes")
    LANDSCAPES,

    /** Real places around the world. */
    @SerialName("places")
    PLACES,

    /** A few figures and a short scene that they act out. */
    @SerialName("stories")
    STORIES,
}

/** A traced animation that ships next to the manifests. */
@Serializable
data class FilmSpec(
    /** File name in the themes folder. */
    val file: String,
    /** The moment that stands for the whole in still pictures, in seconds. */
    val poster: Float = 0f,
    /** Seconds after which the rest is left out. The film runs to here, then back to its beginning. */
    val until: Float = Float.MAX_VALUE,
    /** Colours the user may change. */
    val tints: List<TintSpec> = emptyList(),
)

/** One colour of a film, offered under a name. */
@Serializable
data class TintSpec(
    val id: String,
    val name: String,
    /** Position in the colour table of the film. Absent for the scene around the figures. */
    val color: Int? = null,
)

@Serializable
data class PlaceSpec(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
)

/** One sheet of paper and whatever is glued to it. */
@Serializable
data class LayerSpec(
    val id: String,
    /** Parallax: 0 is pinned to the sky, 1 is right behind the glass. */
    val depth: Float,
    /** Width after which the layer repeats. */
    val period: Float = 2f,
    /** Atmospheric haze, 0..1. Distant layers use more. */
    val haze: Float = 0f,
    /** Extra sideways travel per second, for cloud layers pushed by wind. */
    val wind: Float = 0f,
    /** The paper clock is drawn directly behind the layer that sets this. */
    val clockBehind: Boolean = false,
    /** Opacity follows cloud cover instead of being solid. */
    val clouds: Boolean = false,
    /** Puts x = 0 in the middle of the screen, for scenery that frames it on every width. */
    val centered: Boolean = false,
    val items: List<LayerItem> = emptyList(),
)

/** Static geometry. Drawn in the order listed. */
@Serializable
sealed interface LayerItem

/**
 * The cut edge of a hill, mountain range, dune or wave.
 *
 * Everything below the crest is filled. There is no bottom edge to author: the scene compiler
 * trims each sheet where nearer ones hide it.
 */
@Serializable
@SerialName("ridge")
data class RidgeSpec(
    val shape: RidgeShape,
    /** Average crest height. */
    val base: Float,
    /** Distance from the average to the highest crest. */
    val height: Float,
    /** Undulations per period. Whole numbers keep the seam invisible. */
    val waves: Int = 2,
    val seed: Int = 1,
    val ink: String,
    /** Colour the ridge fades to at its base. */
    val fill: String = ink,
    /** Vertical swell amplitude, for water. */
    val swell: Float = 0f,
) : LayerItem

@Serializable
enum class RidgeShape {
    @SerialName("hills")
    HILLS,

    @SerialName("jagged")
    JAGGED,

    @SerialName("mesa")
    MESA,

    @SerialName("scallop")
    SCALLOP,

    @SerialName("flat")
    FLAT,
}

/**
 * A single piece of artwork, stood on a ridge or at a fixed height.
 *
 * The ridge is the closest one listed before the prop, or the next one when [behind] is set.
 */
@Serializable
@SerialName("prop")
data class PropSpec(
    val art: String,
    val x: Float,
    /** Fixed height. When absent the prop stands on the ridge at [x]. */
    val y: Float? = null,
    /** Stands behind the crest of the next ridge in the list, which then hides its foot. */
    val behind: Boolean = false,
    /** Pushes the prop down into its ridge. */
    val sink: Float = 0f,
    val scale: Float = 1f,
    val flip: Boolean = false,
    /** How much the top moves in the wind. */
    val sway: Float = 0f,
    val ink: String? = null,
    val detail: String? = null,
) : LayerItem

/** Many props placed by a seeded generator, identical on every device. */
@Serializable
@SerialName("scatter")
data class ScatterSpec(
    val art: List<String>,
    val count: Int,
    val seed: Int,
    val from: Float = 0f,
    val to: Float,
    /** Fixed height. When absent each prop stands on the ridge. */
    val y: Float? = null,
    /** Grows behind the crest of the next ridge in the list, which then hides the roots. */
    val behind: Boolean = false,
    val sink: Float = 0f,
    /** Additional random depth into the ridge, for rows that should not line up. */
    val spread: Float = 0f,
    /** Irregularity of the spacing. Zero gives fence posts, 0.4 a natural wood. */
    val jitter: Float = 0.36f,
    val minScale: Float = 0.8f,
    val maxScale: Float = 1.2f,
    val sway: Float = 0f,
    /** Colours to choose from. Empty keeps each piece's own. */
    val inks: List<String> = emptyList(),
) : LayerItem

/** Something that moves on its own, together with the controls it offers the user. */
@Serializable
data class ActorSpec(
    val id: String,
    val name: String,
    val behavior: Behavior,
    /** Id of the layer this actor is drawn in front of. */
    val layer: String,
    val art: List<String> = emptyList(),
    val inks: List<String> = emptyList(),
    val x: Float = 0f,
    val y: Float,
    /** Vertical variation between individuals. */
    val spread: Float = 0f,
    val scale: Float = 1f,
    /** World units per second at a speed control of 1. Negative travels left. */
    val pace: Float = 0.05f,
    /** Walkers all head the same way instead of passing each other. */
    val oneWay: Boolean = false,
    /** Water a cascade carries without rain, 0..1. At 0 the stream exists only during a downpour. */
    val flow: Float = 1f,
    val seed: Int = 1,
    val film: FilmSpec? = null,
    val controls: List<ControlSpec> = emptyList(),
)

/** Movement styles the engine knows how to animate. */
@Serializable
enum class Behavior {
    /** Wheeled vehicles sharing a road. */
    @SerialName("traffic")
    TRAFFIC,

    /** People and animals on foot. The art's gait decides walking or running. */
    @SerialName("walker")
    WALKER,

    /** Flapping birds that rise and dip. */
    @SerialName("flock")
    FLOCK,

    /** Boats that drift and roll with the swell. */
    @SerialName("boat")
    BOAT,

    /** Balloons and other slow floaters. */
    @SerialName("floater")
    FLOATER,

    /** Fish and whales that arc out of the water. */
    @SerialName("leaper")
    LEAPER,

    /** Blades turning around a fixed hub. */
    @SerialName("rotor")
    ROTOR,

    /** A sweeping lamp, visible at night. */
    @SerialName("beacon")
    BEACON,

    /** A locomotive, its carriages and their smoke. */
    @SerialName("train")
    TRAIN,

    /** A waterfall. [ActorSpec.y] is its lip, [ActorSpec.spread] the drop, [ActorSpec.flow] the water it carries when dry. */
    @SerialName("cascade")
    CASCADE,

    /** A hand-drawn animation, see [ActorSpec.film]. */
    @SerialName("film")
    FILM,
}

/** One user-facing setting. The settings screen renders it according to [kind]. */
@Serializable
data class ControlSpec(
    val id: ControlId,
    val kind: ControlKind,
    val label: String,
    val default: Float,
    val min: Float = 0f,
    val max: Float = 1f,
)

/** What a control changes. Declared as an enum so a typo in a manifest fails to parse. */
@Serializable
enum class ControlId(
    val key: String,
) {
    @SerialName("visible")
    VISIBLE("visible"),

    @SerialName("speed")
    SPEED("speed"),

    @SerialName("amount")
    AMOUNT("amount"),

    @SerialName("size")
    SIZE("size"),

}

@Serializable
enum class ControlKind {
    /** On or off. */
    @SerialName("toggle")
    TOGGLE,

    /** A continuous multiplier. */
    @SerialName("slider")
    SLIDER,

    /** A whole number of individuals. */
    @SerialName("count")
    COUNT,
}
