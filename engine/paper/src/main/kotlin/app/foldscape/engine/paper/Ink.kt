package app.foldscape.engine.paper

/**
 * Names for the paper colours a palette must provide.
 *
 * Geometry stores an ink's ordinal, never a colour. Recolouring the whole scene for night, a
 * season or fog is therefore one uniform upload: no vertex or texture is touched.
 */
enum class Ink(
    /** How this ink reacts to daylight. */
    val role: Role = Role.SURFACE,
    /** How much lying snow hides this ink, 0..1. Flat ground holds more than a steep pine. */
    val snow: Float = 0f,
) {
    CLOUD,
    CLOUD_SHADE,
    SUN(Role.LUMINOUS),
    SUN_RIM(Role.LUMINOUS),
    SUN_GLOW(Role.LUMINOUS),
    MOON(Role.LUMINOUS),
    MOON_DARK(Role.LUMINOUS),
    RANGE_FAR(snow = 0.3f),
    RANGE(snow = 0.42f),
    RANGE_SHADE(snow = 0.36f),
    SNOWCAP,
    HILL_1(snow = 0.88f),
    HILL_2(snow = 0.86f),
    HILL_3(snow = 0.84f),
    HILL_4(snow = 0.8f),
    GROUND(snow = 0.74f),
    LEAF_1(snow = 0.62f),
    LEAF_2(snow = 0.66f),
    LEAF_3(snow = 0.6f),
    PINE(snow = 0.46f),
    TRUNK(snow = 0.08f),
    WATER_1,
    WATER_2,
    WATER_3,
    FOAM,
    WALL,
    ROOF(snow = 0.9f),
    WOOD(snow = 0.12f),
    ROAD(snow = 0.4f),
    ACCENT_1,
    ACCENT_2,
    ACCENT_3,
    SKIN,
    DARK,

    /** Vehicle windows, which stay dark at night. */
    TINT,

    /** Air at the foot of distant layers. Always the current haze colour, never a palette's. */
    MIST,

    /** Window panes: dark by day, lamplit by night. */
    GLASS(Role.WINDOW),

    /** Additive light that is off by day. */
    GLOW(Role.LIGHT),
    BEAM(Role.LIGHT),
    EMBER(Role.LIGHT),
    CLOCK(Role.LUMINOUS),
    ;

    enum class Role {
        /** Shaded by ambient light. */
        SURFACE,

        /** Keeps its own brightness at night. */
        LUMINOUS,
        WINDOW,
        LIGHT,
    }

    companion object {
        val COUNT = entries.size
        private val byName = entries.associateBy { it.name }

        fun named(name: String): Ink = requireNotNull(byName[name]) { "unknown ink \"$name\"" }
    }
}
